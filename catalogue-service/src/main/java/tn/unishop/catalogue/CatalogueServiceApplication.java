package tn.unishop.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice « Catalogue » : produits, recherche, disponibilité et stock.
 * Seul propriétaire des données produits (base catalogue_db).
 */
@SpringBootApplication
public class CatalogueServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatalogueServiceApplication.class, args);
    }
}
