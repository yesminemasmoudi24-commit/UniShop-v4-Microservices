package tn.unishop.commande.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Ligne de commande : référence le produit par son identifiant et copie son nom et son prix. */
@Entity
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id")
    private Commande commande;

    @Column(name = "produit_id", nullable = false)
    private Integer produitId;

    @Column(name = "produit_nom", nullable = false, length = 120)
    private String produitNom;

    @Column(nullable = false)
    private int quantite;

    @Column(name = "prix_unitaire", nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    protected LigneCommande() { }

    LigneCommande(Commande commande, Integer produitId, String produitNom, BigDecimal prixUnitaire, int quantite) {
        this.commande = commande;
        this.produitId = produitId;
        this.produitNom = produitNom;
        this.prixUnitaire = prixUnitaire;
        this.quantite = quantite;
    }

    public BigDecimal getSousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }

    public Integer getProduitId() { return produitId; }
    public String getProduitNom() { return produitNom; }
    public int getQuantite() { return quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
}
