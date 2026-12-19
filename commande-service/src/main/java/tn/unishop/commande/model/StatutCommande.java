package tn.unishop.commande.model;

import java.util.Map;
import java.util.Set;

/** EN_ATTENTE -> CONFIRMEE -> EXPEDIEE ; ANNULEE possible avant l'expédition (comme la v2). */
public enum StatutCommande {
    EN_ATTENTE, CONFIRMEE, EXPEDIEE, ANNULEE;

    private static final Map<StatutCommande, Set<StatutCommande>> TRANSITIONS = Map.of(
            EN_ATTENTE, Set.of(CONFIRMEE, ANNULEE),
            CONFIRMEE, Set.of(EXPEDIEE, ANNULEE),
            EXPEDIEE, Set.of(),
            ANNULEE, Set.of());

    public boolean peutPasserA(StatutCommande cible) {
        return TRANSITIONS.get(this).contains(cible);
    }
}
