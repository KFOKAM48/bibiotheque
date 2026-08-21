package com.ibizabroker.bibliotheque.entity;

import java.util.EnumSet;
import java.util.Set;

public enum StatutReservation {

    EN_ATTENTE,
    DISPONIBLE,
    ANNULEE,
    EXPIREE,
    HONOREE;

    /**
     * Une réservation est dite active si son statut est EN_ATTENTE ou DISPONIBLE.
     */
    public static final Set<StatutReservation> ACTIFS = EnumSet.of(EN_ATTENTE, DISPONIBLE);

    /**
     * RG-06 : une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état.
     */
    public static final Set<StatutReservation> TERMINAUX = EnumSet.of(ANNULEE, EXPIREE, HONOREE);

    public boolean estActif() {
        return ACTIFS.contains(this);
    }

    public boolean estTerminal() {
        return TERMINAUX.contains(this);
    }
}
