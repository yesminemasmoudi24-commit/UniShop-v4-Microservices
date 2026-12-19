package tn.unishop.catalogue.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.unishop.catalogue.repository.ProduitRepository;

/**
 * Les produits de démonstration sont insérés par src/main/resources/data.sql
 * (identifiants fixes + INSERT IGNORE), et non plus ici.
 *
 * Ancienne version : « si la table est vide, insérer 4 produits ». Avec deux instances
 * démarrées en même temps sur une base vide, chacune voyait 0 produit et insérait les siens :
 * 8 produits et des identifiants mélangés (condition de course). Cette classe se contente
 * désormais de journaliser l'état du catalogue au démarrage.
 */
@Component
public class DonneesInitiales implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DonneesInitiales.class);

    private final ProduitRepository produits;

    public DonneesInitiales(ProduitRepository produits) {
        this.produits = produits;
    }

    @Override
    public void run(String... args) {
        LOG.info("Catalogue prêt : {} produit(s) dans catalogue_db", produits.count());
    }
}
