package tn.unishop.catalogue.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Produit du catalogue. Les règles de stock sont portées par l'entité, comme dans la v2. */
@Entity
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Column(nullable = false, length = 80)
    private String categorie;

    @Column(nullable = false)
    private int stock;

    protected Produit() { }

    public Produit(String nom, String description, BigDecimal prix, String categorie, int stock) {
        this.nom = nom; this.description = description; this.prix = prix; this.categorie = categorie; this.stock = stock;
    }

    public boolean estDisponible(int quantite) {
        return quantite > 0 && stock >= quantite;
    }

    public void retirerDuStock(int quantite) {
        if (!estDisponible(quantite)) throw new IllegalStateException("Stock insuffisant pour le produit " + id);
        stock -= quantite;
    }

    public void remettreEnStock(int quantite) {
        if (quantite < 1) throw new IllegalArgumentException("Quantité invalide : " + quantite);
        stock += quantite;
    }

    public Integer getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public BigDecimal getPrix() { return prix; }
    public String getCategorie() { return categorie; }
    public int getStock() { return stock; }
}
