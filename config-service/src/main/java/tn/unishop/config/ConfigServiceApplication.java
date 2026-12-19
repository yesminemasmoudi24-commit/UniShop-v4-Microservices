package tn.unishop.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Configuration centralisée : chaque microservice récupère au démarrage son fichier
 * (catalogue-service.yml, commande-service.yml...) et le fichier commun application.yml.
 * Exemple : http://localhost:8888/catalogue-service/default
 */
@SpringBootApplication
@EnableConfigServer
public class ConfigServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConfigServiceApplication.class, args);
    }
}
