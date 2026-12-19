package tn.unishop.catalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Interfaces publiques et internes du catalogue (H2, données initiales : 4 produits). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogueApiTest {

    @Autowired MockMvc mvc;

    @Test
    @DisplayName("API publique : catalogue, recherche, disponibilité")
    void apiPublique() throws Exception {
        mvc.perform(get("/api/produits")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(4)))
           .andExpect(header().exists("X-Instance"));
        mvc.perform(get("/api/produits").param("q", "souris")).andExpect(jsonPath("$[0].nom").value("Souris sans fil"));
        mvc.perform(get("/api/produits/2/disponibilite").param("quantite", "50"))
           .andExpect(jsonPath("$.disponible").value(false));
        mvc.perform(get("/api/produits/999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Réservation interne : le stock diminue ; libération : il remonte")
    void reservationEtLiberation() throws Exception {
        mvc.perform(post("/internal/produits/2/reservation").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":3}"))
           .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(37)).andExpect(jsonPath("$.prix").value(49.9));
        mvc.perform(post("/internal/produits/2/liberation").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":3}"))
           .andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(40));
    }

    @Test
    @DisplayName("Réservation au-delà du stock : 409 et stock inchangé")
    void reservationStockInsuffisant() throws Exception {
        mvc.perform(post("/internal/produits/2/reservation").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":1000}"))
           .andExpect(status().isConflict()).andExpect(jsonPath("$.statut").value(409));
        mvc.perform(get("/api/produits/2")).andExpect(jsonPath("$.stock").value(40));
    }

    @Test
    @DisplayName("Quantité invalide : 400")
    void quantiteInvalide() throws Exception {
        mvc.perform(post("/internal/produits/2/reservation").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":0}"))
           .andExpect(status().isBadRequest());
    }
}
