package tn.unishop.catalogue.dto;

import jakarta.validation.constraints.Min;
import tn.unishop.catalogue.model.Produit;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/** Contrat JSON du catalogue : identique à celui de UniShop v2 pour les clients existants. */
public final class Dtos {

    private Dtos() { }

    public record ProduitDTO(Integer id, String nom, String description, BigDecimal prix, String categorie,
                             int stock, boolean disponible) {
        public static ProduitDTO depuis(Produit p) {
            return new ProduitDTO(p.getId(), p.getNom(), p.getDescription(), p.getPrix(), p.getCategorie(),
                    p.getStock(), p.getStock() > 0);
        }
    }

    public record DisponibiliteDTO(Integer produitId, int quantiteDemandee, int stock, boolean disponible) { }

    /** Corps des appels internes de réservation / libération de stock. */
    public record QuantiteRequest(@Min(value = 1, message = "La quantité doit être supérieure à zéro.") int quantite) { }

    public record ErreurDTO(LocalDateTime horodatage, int statut, String erreur, String message, String chemin,
                            Map<String, String> details) { }
}
