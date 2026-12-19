package tn.unishop.catalogue.web;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tn.unishop.catalogue.dto.Dtos.DisponibiliteDTO;
import tn.unishop.catalogue.dto.Dtos.ProduitDTO;
import tn.unishop.catalogue.dto.Dtos.QuantiteRequest;
import tn.unishop.catalogue.service.CatalogueService;

import java.util.List;

/**
 * Interfaces du catalogue.
 * - /api/produits/**      : API PUBLIQUE, exposée par la gateway (même contrat que UniShop v2).
 * - /internal/produits/** : API INTERNE, appelée par commande-service ; non routée par la gateway.
 */
@RestController
public class ProduitController {

    private final CatalogueService service;

    public ProduitController(CatalogueService service) {
        this.service = service;
    }

    @GetMapping("/api/produits")
    public List<ProduitDTO> lister(@RequestParam(name = "q", required = false) String q) {
        return service.lister(q);
    }

    @GetMapping("/api/produits/{id}")
    public ProduitDTO trouver(@PathVariable int id) {
        return service.trouver(id);
    }

    @GetMapping("/api/produits/{id}/disponibilite")
    public DisponibiliteDTO disponibilite(@PathVariable int id, @RequestParam(defaultValue = "1") int quantite) {
        return service.disponibilite(id, quantite);
    }

    @PostMapping("/internal/produits/{id}/reservation")
    public ProduitDTO reserver(@PathVariable int id, @Valid @RequestBody QuantiteRequest requete) {
        return service.reserver(id, requete.quantite());
    }

    @PostMapping("/internal/produits/{id}/liberation")
    public ProduitDTO liberer(@PathVariable int id, @Valid @RequestBody QuantiteRequest requete) {
        return service.liberer(id, requete.quantite());
    }
}
