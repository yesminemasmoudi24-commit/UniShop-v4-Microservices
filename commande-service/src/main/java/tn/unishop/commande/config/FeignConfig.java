package tn.unishop.commande.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

/** Active les clients OpenFeign (CatalogueClient). Classe séparée : les tests de la couche web ne chargent pas Feign. */
@Configuration
@EnableFeignClients(basePackages = "tn.unishop.commande.client")
public class FeignConfig {
}
