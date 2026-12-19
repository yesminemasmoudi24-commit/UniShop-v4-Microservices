package tn.unishop.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée unique de UniShop (port 9999), comme le proxy Zuul du TP.
 * Les routes (gateway-service.yml dans config-service) dirigent /api/produits/** vers
 * catalogue-service et /api/commandes/** vers commande-service, en répartissant la charge
 * entre les instances enregistrées dans Eureka.
 */
@SpringBootApplication
public class GatewayServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
    }
}
