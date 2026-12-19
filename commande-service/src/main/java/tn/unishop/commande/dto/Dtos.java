package tn.unishop.commande.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import tn.unishop.commande.model.Commande;
import tn.unishop.commande.model.LigneCommande;
import tn.unishop.commande.model.StatutCommande;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Contrat JSON des commandes : identique à UniShop v2, donc compatible avec l'orchestrateur v3. */
public final class Dtos {

    private Dtos() { }

    public record CommandeRequest(
            @NotBlank(message = "Le nom est obligatoire.") @Size(max = 120) String nom,
            @NotBlank(message = "L'e-mail est obligatoire.") @Email(message = "L'e-mail n'est pas valide.") @Size(max = 180) String email,
            @NotEmpty(message = "La commande doit contenir au moins une ligne.") List<@Valid LigneRequest> lignes) {

        public record LigneRequest(@NotNull(message = "produitId est obligatoire.") Integer produitId,
                                   @Min(value = 1, message = "La quantité doit être supérieure à zéro.") int quantite) { }
    }

    public record StatutRequest(@NotNull(message = "Le statut est obligatoire.") StatutCommande statut) { }

    public record CommandeDTO(Integer id, LocalDateTime dateCommande, StatutCommande statut, BigDecimal montantTotal,
                              ClientDTO client, List<LigneDTO> lignes) {

        public record ClientDTO(Integer id, String nom, String email) { }

        public record LigneDTO(Integer produitId, String produit, int quantite, BigDecimal prixUnitaire, BigDecimal sousTotal) {
            static LigneDTO depuis(LigneCommande l) {
                return new LigneDTO(l.getProduitId(), l.getProduitNom(), l.getQuantite(), l.getPrixUnitaire(), l.getSousTotal());
            }
        }

        public static CommandeDTO depuis(Commande c) {
            return new CommandeDTO(c.getId(), c.getDateCommande(), c.getStatut(), c.getMontantTotal(),
                    new ClientDTO(c.getClient().getId(), c.getClient().getNom(), c.getClient().getEmail()),
                    c.getLignes().stream().map(LigneDTO::depuis).toList());
        }
    }

    public record ErreurDTO(LocalDateTime horodatage, int statut, String erreur, String message, String chemin,
                            Map<String, String> details) { }
}
