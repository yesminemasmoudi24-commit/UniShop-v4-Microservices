package tn.unishop.catalogue.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tn.unishop.catalogue.dto.Dtos.ErreurDTO;
import tn.unishop.catalogue.service.CatalogueService.RequeteInvalideException;
import tn.unishop.catalogue.service.CatalogueService.RessourceIntrouvableException;
import tn.unishop.catalogue.service.CatalogueService.StockInsuffisantException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Erreurs JSON au même format que UniShop v2. */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    @ExceptionHandler(RessourceIntrouvableException.class)
    ResponseEntity<ErreurDTO> introuvable(RuntimeException e, HttpServletRequest r) { return rep(HttpStatus.NOT_FOUND, e.getMessage(), r, null); }

    @ExceptionHandler(StockInsuffisantException.class)
    ResponseEntity<ErreurDTO> stock(RuntimeException e, HttpServletRequest r) { return rep(HttpStatus.CONFLICT, e.getMessage(), r, null); }

    @ExceptionHandler({RequeteInvalideException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErreurDTO> invalide(Exception e, HttpServletRequest r) {
        String msg = e instanceof RequeteInvalideException ? e.getMessage() : "Corps de requête JSON illisible.";
        return rep(HttpStatus.BAD_REQUEST, msg, r, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErreurDTO> validation(MethodArgumentNotValidException e, HttpServletRequest r) {
        Map<String, String> champs = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> champs.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return rep(HttpStatus.BAD_REQUEST, "Données invalides.", r, champs);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErreurDTO> type(MethodArgumentTypeMismatchException e, HttpServletRequest r) {
        return rep(HttpStatus.BAD_REQUEST, "Valeur invalide pour « " + e.getName() + " » : " + e.getValue(), r, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErreurDTO> route(NoResourceFoundException e, HttpServletRequest r) {
        return rep(HttpStatus.NOT_FOUND, "Ressource inexistante : " + r.getRequestURI(), r, null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErreurDTO> autre(Exception e, HttpServletRequest r) {
        LOG.error("Erreur inattendue sur {}", r.getRequestURI(), e);
        return rep(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne du catalogue.", r, null);
    }

    private static ResponseEntity<ErreurDTO> rep(HttpStatus s, String msg, HttpServletRequest r, Map<String, String> details) {
        return ResponseEntity.status(s).body(new ErreurDTO(LocalDateTime.now(), s.value(), s.getReasonPhrase(), msg,
                r.getRequestURI(), details));
    }
}
