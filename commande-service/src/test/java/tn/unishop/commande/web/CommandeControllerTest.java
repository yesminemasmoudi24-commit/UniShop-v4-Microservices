package tn.unishop.commande.web;

import feign.FeignException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.unishop.commande.dto.Dtos.CommandeDTO;
import tn.unishop.commande.model.StatutCommande;
import tn.unishop.commande.service.CommandeService;
import tn.unishop.commande.service.Exceptions.StockInsuffisantException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Contrat HTTP de commande-service : codes et format JSON identiques à UniShop v2, plus le 503. */
@WebMvcTest(CommandeController.class)
class CommandeControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean CommandeService service;

    private static final String CORPS = """
            {"nom":"Dupont","email":"dupont@example.com","lignes":[{"produitId":2,"quantite":2}]}
            """;

    @Test
    @DisplayName("POST valide : 201 + Location")
    void creation() throws Exception {
        when(service.passerCommande(any())).thenReturn(new CommandeDTO(10, LocalDateTime.now(), StatutCommande.EN_ATTENTE,
                new BigDecimal("99.80"), new CommandeDTO.ClientDTO(1, "Dupont", "dupont@example.com"), List.of()));

        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(CORPS))
           .andExpect(status().isCreated())
           .andExpect(header().string("Location", containsString("/api/commandes/10")))
           .andExpect(jsonPath("$.montantTotal").value(99.8));
    }

    @Test
    @DisplayName("Données invalides : 400 avec le détail par champ")
    void validation() throws Exception {
        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"email\":\"x\",\"lignes\":[]}"))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.details.email").exists());
    }

    @Test
    @DisplayName("Stock insuffisant (réponse du catalogue) : 409")
    void stockInsuffisant() throws Exception {
        when(service.passerCommande(any())).thenThrow(new StockInsuffisantException("Stock insuffisant pour « Souris sans fil »"));

        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(CORPS))
           .andExpect(status().isConflict())
           .andExpect(jsonPath("$.message").value(containsString("Stock insuffisant")));
    }

    @Test
    @DisplayName("Catalogue indisponible : 503, pas de 500")
    void catalogueIndisponible() throws Exception {
        when(service.passerCommande(any())).thenThrow(FeignException.class);

        mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(CORPS))
           .andExpect(status().isServiceUnavailable())
           .andExpect(jsonPath("$.statut").value(503));
    }
}
