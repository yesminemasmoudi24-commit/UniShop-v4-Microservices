package tn.unishop.commande.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id")
    private Client client;

    @Column(name = "date_commande", nullable = false)
    private LocalDateTime dateCommande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutCommande statut;

    @Column(name = "montant_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneCommande> lignes = new ArrayList<>();

    protected Commande() { }

    public Commande(Client client) {
        this.client = client;
        this.dateCommande = LocalDateTime.now();
        this.statut = StatutCommande.EN_ATTENTE;
    }

    public void ajouterLigne(Integer produitId, String produitNom, BigDecimal prixUnitaire, int quantite) {
        lignes.add(new LigneCommande(this, produitId, produitNom, prixUnitaire, quantite));
        montantTotal = lignes.stream().map(LigneCommande::getSousTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void changerStatut(StatutCommande nouveau) {
        if (!statut.peutPasserA(nouveau)) {
            throw new IllegalStateException("Transition interdite : " + statut + " -> " + nouveau);
        }
        statut = nouveau;
    }

    public Integer getId() { return id; }
    public Client getClient() { return client; }
    public LocalDateTime getDateCommande() { return dateCommande; }
    public StatutCommande getStatut() { return statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public List<LigneCommande> getLignes() { return Collections.unmodifiableList(lignes); }
}
