package tn.unishop.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.catalogue.dto.Dtos.DisponibiliteDTO;
import tn.unishop.catalogue.dto.Dtos.ProduitDTO;
import tn.unishop.catalogue.model.Produit;
import tn.unishop.catalogue.repository.ProduitRepository;

import java.util.List;

/** Cas d'utilisation du catalogue, dont la réservation de stock demandée par commande-service. */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final ProduitRepository produits;

    public CatalogueService(ProduitRepository produits) {
        this.produits = produits;
    }

    public List<ProduitDTO> lister(String terme) {
        List<Produit> resultat = (terme == null || terme.isBlank())
                ? produits.findAllByOrderByNomAsc()
                : produits.rechercher(terme.trim());
        return resultat.stream().map(ProduitDTO::depuis).toList();
    }

    public ProduitDTO trouver(int id) {
        return ProduitDTO.depuis(charger(id));
    }

    public DisponibiliteDTO disponibilite(int id, int quantite) {
        if (quantite < 1) throw new RequeteInvalideException("La quantité doit être supérieure à zéro.");
        Produit p = charger(id);
        return new DisponibiliteDTO(p.getId(), quantite, p.getStock(), p.estDisponible(quantite));
    }

    /** Réserve (retire) du stock pour une commande. Renvoie le produit avec son prix courant. */
    @Transactional
    public ProduitDTO reserver(int id, int quantite) {
        Produit p = produits.findByIdPourMiseAJour(id).orElseThrow(() -> new RessourceIntrouvableException("Produit", id));
        if (!p.estDisponible(quantite)) {
            throw new StockInsuffisantException(p.getNom(), quantite, p.getStock());
        }
        p.retirerDuStock(quantite);
        return ProduitDTO.depuis(p);
    }

    /** Libère du stock (commande annulée, ou compensation d'une commande qui n'a pas abouti). */
    @Transactional
    public ProduitDTO liberer(int id, int quantite) {
        Produit p = produits.findByIdPourMiseAJour(id).orElseThrow(() -> new RessourceIntrouvableException("Produit", id));
        p.remettreEnStock(quantite);
        return ProduitDTO.depuis(p);
    }

    private Produit charger(int id) {
        return produits.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Produit", id));
    }

    // --- Exceptions métier du catalogue
    public static class RessourceIntrouvableException extends RuntimeException {
        public RessourceIntrouvableException(String ressource, Object id) { super(ressource + " introuvable : " + id); }
    }

    public static class StockInsuffisantException extends RuntimeException {
        public StockInsuffisantException(String produit, int demande, int disponible) {
            super("Stock insuffisant pour « " + produit + " » : demandé " + demande + ", disponible " + disponible + ".");
        }
    }

    public static class RequeteInvalideException extends RuntimeException {
        public RequeteInvalideException(String message) { super(message); }
    }
}
