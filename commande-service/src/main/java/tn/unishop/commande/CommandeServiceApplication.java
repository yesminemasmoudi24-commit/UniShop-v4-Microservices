package tn.unishop.commande;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice « Commandes » : clients, commandes, cycle de vie des commandes.
 * Seul propriétaire des données de commande (base commande_db). Il ne lit jamais
 * la base du catalogue : le stock est réservé en appelant catalogue-service (voir FeignConfig).
 */
@SpringBootApplication
public class CommandeServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CommandeServiceApplication.class, args);
    }
}
