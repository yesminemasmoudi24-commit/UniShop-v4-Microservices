package tn.unishop.commande.web;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.commande.dto.Dtos.CommandeDTO;
import tn.unishop.commande.dto.Dtos.CommandeRequest;
import tn.unishop.commande.dto.Dtos.StatutRequest;
import tn.unishop.commande.service.CommandeService;

import java.net.URI;
import java.util.List;

/** API publique des commandes (exposée par la gateway) : même contrat que UniShop v2. */
@RestController
@RequestMapping("/api/commandes")
public class CommandeController {

    private final CommandeService service;

    public CommandeController(CommandeService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CommandeDTO> passer(@Valid @RequestBody CommandeRequest requete) {
        CommandeDTO creee = service.passerCommande(requete);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creee.id()).toUri();
        return ResponseEntity.created(location).body(creee);
    }

    @GetMapping
    public List<CommandeDTO> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public CommandeDTO trouver(@PathVariable int id) {
        return service.trouver(id);
    }

    @PatchMapping("/{id}/statut")
    public CommandeDTO changerStatut(@PathVariable int id, @Valid @RequestBody StatutRequest requete) {
        return service.changerStatut(id, requete.statut());
    }
}
