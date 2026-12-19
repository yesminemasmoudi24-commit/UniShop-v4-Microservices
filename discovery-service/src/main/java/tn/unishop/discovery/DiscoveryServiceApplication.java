package tn.unishop.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Annuaire des microservices (Eureka) : chaque instance s'y enregistre sous le nom de son service.
 * La gateway et commande-service y trouvent les adresses des instances de catalogue-service.
 * Tableau de bord : http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication.class, args);
    }
}
