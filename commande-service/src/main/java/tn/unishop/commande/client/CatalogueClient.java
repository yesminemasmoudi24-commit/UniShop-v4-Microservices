package tn.unishop.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;

/**
 * Interface de communication commande-service -> catalogue-service (REST synchrone).
 * « catalogue-service » est le NOM dans Eureka, pas une adresse : OpenFeign obtient les
 * instances disponibles et répartit les appels entre elles (Spring Cloud LoadBalancer).
 * Les erreurs HTTP du catalogue sont traduites par CatalogueErrorDecoder.
 */
@FeignClient(name = "catalogue-service")
public interface CatalogueClient {

    record Quantite(int quantite) { }

    record ProduitCatalogue(Integer id, String nom, BigDecimal prix, int stock) { }

    @PostMapping("/internal/produits/{id}/reservation")
    ProduitCatalogue reserver(@PathVariable("id") int produitId, @RequestBody Quantite quantite);

    @PostMapping("/internal/produits/{id}/liberation")
    ProduitCatalogue liberer(@PathVariable("id") int produitId, @RequestBody Quantite quantite);
}
