package tn.unishop.commande.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;
import tn.unishop.commande.service.Exceptions.RegleMetierException;
import tn.unishop.commande.service.Exceptions.RequeteInvalideException;
import tn.unishop.commande.service.Exceptions.RessourceIntrouvableException;
import tn.unishop.commande.service.Exceptions.StockInsuffisantException;

import java.io.InputStream;

/**
 * Traduit les réponses d'erreur de catalogue-service en exceptions métier de commande-service,
 * en reprenant le message JSON du catalogue (ex. « Stock insuffisant pour ... »).
 */
@Component
public class CatalogueErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder parDefaut = new Default();
    private final ObjectMapper json;

    public CatalogueErrorDecoder(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public Exception decode(String methode, Response reponse) {
        String message = lireMessage(reponse);
        return switch (reponse.status()) {
            case 400 -> new RequeteInvalideException(message);
            case 404 -> new RessourceIntrouvableException(message);
            case 409 -> new StockInsuffisantException(message);
            case 422 -> new RegleMetierException(message);
            default -> parDefaut.decode(methode, reponse);
        };
    }

    private String lireMessage(Response reponse) {
        if (reponse.body() == null) return "Erreur du catalogue (HTTP " + reponse.status() + ").";
        try (InputStream corps = reponse.body().asInputStream()) {
            JsonNode noeud = json.readTree(corps);
            return noeud.hasNonNull("message") ? noeud.get("message").asText() : noeud.toString();
        } catch (Exception e) {
            return "Erreur du catalogue (HTTP " + reponse.status() + ").";
        }
    }
}
