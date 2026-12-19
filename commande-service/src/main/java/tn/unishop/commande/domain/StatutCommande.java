package tn.unishop.commande.domain;

import java.util.EnumSet;
import java.util.Set;

public enum StatutCommande {
    EN_ATTENTE, VALIDEE, EXPEDIEE, ANNULEE;

    public Set<StatutCommande> suivantsPossibles() {
        return switch (this) {
            case EN_ATTENTE -> EnumSet.of(VALIDEE, ANNULEE);
            case VALIDEE -> EnumSet.of(EXPEDIEE, ANNULEE);
            default -> EnumSet.noneOf(StatutCommande.class);
        };
    }
    public boolean peutPasserA(StatutCommande s) { return suivantsPossibles().contains(s); }
}
