package tn.unishop.commande.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.client.CatalogueClient.ProduitCatalogue;
import tn.unishop.commande.client.CatalogueClient.Quantite;
import tn.unishop.commande.dto.Dtos.CommandeDTO;
import tn.unishop.commande.dto.Dtos.CommandeRequest;
import tn.unishop.commande.dto.Dtos.CommandeRequest.LigneRequest;
import tn.unishop.commande.model.Client;
import tn.unishop.commande.model.Commande;
import tn.unishop.commande.model.LigneCommande;
import tn.unishop.commande.model.StatutCommande;
import tn.unishop.commande.repository.ClientRepository;
import tn.unishop.commande.repository.CommandeRepository;
import tn.unishop.commande.service.Exceptions.RegleMetierException;
import tn.unishop.commande.service.Exceptions.RequeteInvalideException;
import tn.unishop.commande.service.Exceptions.RessourceIntrouvableException;

import java.util.*;

/**
 * Cas d'utilisation des commandes.
 *
 * Dans la v2, une seule transaction SQL couvrait le stock ET la commande. Ici, le stock vit dans
 * une autre base (catalogue-service) : il n'y a plus de transaction commune. La cohérence est
 * assurée par COMPENSATION (motif « saga ») : on réserve le stock ligne par ligne auprès du
 * catalogue ; si une réservation ou l'enregistrement échoue, les réservations déjà faites sont
 * libérées.
 */
@Service
@Transactional(readOnly = true)
public class CommandeService {

    private static final Logger LOG = LoggerFactory.getLogger(CommandeService.class);

    private final CommandeRepository commandes;
    private final ClientRepository clients;
    private final CatalogueClient catalogue;

    public CommandeService(CommandeRepository commandes, ClientRepository clients, CatalogueClient catalogue) {
        this.commandes = commandes;
        this.clients = clients;
        this.catalogue = catalogue;
    }

    @Transactional
    public CommandeDTO passerCommande(CommandeRequest requete) {
        verifierProduitsUniques(requete.lignes());

        List<LigneRequest> reservees = new ArrayList<>();
        try {
            String email = requete.email().trim();
            Client client = clients.findFirstByEmailIgnoreCaseOrderByIdAsc(email)
                    .orElseGet(() -> clients.save(new Client(requete.nom().trim(), email)));
            client.renommer(requete.nom());

            Commande commande = new Commande(client);
            List<LigneRequest> lignes = requete.lignes().stream()
                    .sorted(Comparator.comparing(LigneRequest::produitId)).toList();
            for (LigneRequest ligne : lignes) {
                // Appel REST vers catalogue-service : réserve le stock et renvoie le prix courant
                ProduitCatalogue produit = catalogue.reserver(ligne.produitId(), new Quantite(ligne.quantite()));
                reservees.add(ligne);
                commande.ajouterLigne(produit.id(), produit.nom(), produit.prix(), ligne.quantite());
            }
            // saveAndFlush : une erreur SQL survient ici (et déclenche la compensation), pas au commit
            return CommandeDTO.depuis(commandes.saveAndFlush(commande));
        } catch (RuntimeException e) {
            compenser(reservees);
            throw e;
        }
    }

    public CommandeDTO trouver(int id) {
        return CommandeDTO.depuis(charger(id));
    }

    public List<CommandeDTO> lister() {
        return commandes.findAllByOrderByIdDesc().stream().map(CommandeDTO::depuis).toList();
    }

    /** Une annulation libère le stock dans catalogue-service. */
    @Transactional
    public CommandeDTO changerStatut(int id, StatutCommande nouveau) {
        Commande commande = charger(id);
        if (!commande.getStatut().peutPasserA(nouveau)) {
            throw new RegleMetierException("Transition interdite : " + commande.getStatut() + " -> " + nouveau + ".");
        }
        if (nouveau == StatutCommande.ANNULEE) {
            for (LigneCommande ligne : commande.getLignes()) {
                catalogue.liberer(ligne.getProduitId(), new Quantite(ligne.getQuantite()));
            }
        }
        commande.changerStatut(nouveau);
        return CommandeDTO.depuis(commande);
    }

    /** Compensation : rend au catalogue le stock réservé pour une commande qui n'a pas abouti. */
    private void compenser(List<LigneRequest> reservees) {
        for (LigneRequest ligne : reservees) {
            try {
                catalogue.liberer(ligne.produitId(), new Quantite(ligne.quantite()));
                LOG.info("[Compensation] stock libéré : produit {} x {}", ligne.produitId(), ligne.quantite());
            } catch (RuntimeException echec) {
                // Incohérence à traiter manuellement : on la trace clairement
                LOG.error("[Compensation] ÉCHEC de libération du produit {} x {}", ligne.produitId(), ligne.quantite(), echec);
            }
        }
    }

    private Commande charger(int id) {
        return commandes.findDetailById(id).orElseThrow(() -> new RessourceIntrouvableException("Commande", id));
    }

    private static void verifierProduitsUniques(List<LigneRequest> lignes) {
        Set<Integer> vus = new HashSet<>();
        for (LigneRequest l : lignes) {
            if (!vus.add(l.produitId())) {
                throw new RequeteInvalideException("Le produit " + l.produitId()
                        + " apparaît plusieurs fois : regroupez les quantités sur une seule ligne.");
            }
        }
    }
}
