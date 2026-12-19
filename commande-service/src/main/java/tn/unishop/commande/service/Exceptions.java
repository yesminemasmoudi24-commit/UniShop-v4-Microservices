package tn.unishop.commande.service;

/** Exceptions métier de commande-service, traduites en codes HTTP par GestionnaireErreurs. */
public final class Exceptions {

    private Exceptions() { }

    /** 404 */
    public static class RessourceIntrouvableException extends RuntimeException {
        public RessourceIntrouvableException(String message) { super(message); }
        public RessourceIntrouvableException(String ressource, Object id) { super(ressource + " introuvable : " + id); }
    }

    /** 409 : stock insuffisant (réponse du catalogue) */
    public static class StockInsuffisantException extends RuntimeException {
        public StockInsuffisantException(String message) { super(message); }
    }

    /** 409 : règle du cycle de vie (transition interdite) */
    public static class RegleMetierException extends RuntimeException {
        public RegleMetierException(String message) { super(message); }
    }

    /** 400 */
    public static class RequeteInvalideException extends RuntimeException {
        public RequeteInvalideException(String message) { super(message); }
    }
}
