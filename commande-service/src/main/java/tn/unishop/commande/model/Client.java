package tn.unishop.commande.model;

import jakarta.persistence.*;

@Entity
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(nullable = false, length = 180)
    private String email;

    protected Client() { }

    public Client(String nom, String email) {
        this.nom = nom;
        this.email = email;
    }

    public void renommer(String nouveauNom) {
        if (nouveauNom != null && !nouveauNom.isBlank()) this.nom = nouveauNom.trim();
    }

    public Integer getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }
}
