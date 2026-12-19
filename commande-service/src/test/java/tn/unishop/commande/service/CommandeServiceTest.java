package tn.unishop.commande.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.client.CatalogueClient.ProduitCatalogue;
import tn.unishop.commande.client.CatalogueClient.Quantite;
import tn.unishop.commande.dto.Dtos.CommandeDTO;
import tn.unishop.commande.dto.Dtos.CommandeRequest;
import tn.unishop.commande.dto.Dtos.CommandeRequest.LigneRequest;
import tn.unishop.commande.model.Client;
import tn.unishop.commande.model.Commande;
import tn.unishop.commande.model.StatutCommande;
import tn.unishop.commande.repository.ClientRepository;
import tn.unishop.commande.repository.CommandeRepository;
import tn.unishop.commande.service.Exceptions.RegleMetierException;
import tn.unishop.commande.service.Exceptions.StockInsuffisantException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Logique de commande et compensation, avec catalogue-service simulé. */
@ExtendWith(MockitoExtension.class)
class CommandeServiceTest {

    @Mock CommandeRepository commandes;
    @Mock ClientRepository clients;
    @Mock CatalogueClient catalogue;
    @InjectMocks CommandeService service;

    private static CommandeRequest requete(LigneRequest... lignes) {
        return new CommandeRequest("Dupont", "dupont@example.com", List.of(lignes));
    }

    private void nouveauClient() {
        when(clients.findFirstByEmailIgnoreCaseOrderByIdAsc(anyString())).thenReturn(Optional.empty());
        when(clients.save(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Commande : stock réservé auprès du catalogue, prix du catalogue, total calculé")
    void passerCommande() {
        nouveauClient();
        when(catalogue.reserver(2, new Quantite(2)))
                .thenReturn(new ProduitCatalogue(2, "Souris sans fil", new BigDecimal("49.90"), 38));
        when(commandes.saveAndFlush(any(Commande.class))).thenAnswer(inv -> inv.getArgument(0));

        CommandeDTO resultat = service.passerCommande(requete(new LigneRequest(2, 2)));

        assertThat(resultat.montantTotal()).isEqualByComparingTo("99.80");
        assertThat(resultat.lignes()).singleElement().satisfies(l -> assertThat(l.produit()).isEqualTo("Souris sans fil"));
        verify(catalogue, never()).liberer(anyInt(), any());
    }

    @Test
    @DisplayName("Compensation : la 2e réservation échoue -> la 1re est libérée, rien n'est enregistré")
    void compensationSiUneReservationEchoue() {
        nouveauClient();
        when(catalogue.reserver(2, new Quantite(1)))
                .thenReturn(new ProduitCatalogue(2, "Souris sans fil", new BigDecimal("49.90"), 39));
        when(catalogue.reserver(3, new Quantite(1000)))
                .thenThrow(new StockInsuffisantException("Stock insuffisant pour « Clavier USB »"));

        assertThatThrownBy(() -> service.passerCommande(requete(new LigneRequest(3, 1000), new LigneRequest(2, 1))))
                .isInstanceOf(StockInsuffisantException.class);

        verify(catalogue).liberer(2, new Quantite(1));
        verify(catalogue, never()).liberer(eq(3), any());
        verify(commandes, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Annulation : le stock de chaque ligne est libéré dans le catalogue")
    void annulationLibereLeStock() {
        Commande commande = new Commande(new Client("Dupont", "dupont@example.com"));
        commande.ajouterLigne(2, "Souris sans fil", new BigDecimal("49.90"), 2);
        when(commandes.findDetailById(5)).thenReturn(Optional.of(commande));

        CommandeDTO resultat = service.changerStatut(5, StatutCommande.ANNULEE);

        verify(catalogue).liberer(2, new Quantite(2));
        assertThat(resultat.statut()).isEqualTo(StatutCommande.ANNULEE);
    }

    @Test
    @DisplayName("Transition interdite : aucune libération de stock")
    void transitionInterdite() {
        Commande commande = new Commande(new Client("Dupont", "dupont@example.com"));
        when(commandes.findDetailById(5)).thenReturn(Optional.of(commande));

        assertThatThrownBy(() -> service.changerStatut(5, StatutCommande.EXPEDIEE)).isInstanceOf(RegleMetierException.class);
        verifyNoInteractions(catalogue);
    }
}
