package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Declencheur du balayage RG-04 : passe periodiquement en EXPIREE les
 * reservations dont l'echeance est depassee.
 *
 * <p>Cette classe ne porte aucune regle. Tout le metier vit dans
 * {@link ReservationService#expirerLesReservationsEchues()}, qui se teste sans
 * ordonnanceur ni attente : ici il ne reste que la cadence et la transaction.
 *
 * <p>Desactivable par {@code app.reservation.expiration.enabled=false}, ce dont
 * se servent les tests : un balayage declenche en arriere-plan pendant qu'un
 * test prepare son jeu de donnees rendrait les resultats dependants du moment
 * ou il tombe.
 */
@Component
@ConditionalOnProperty(name = "app.reservation.expiration.enabled",
        havingValue = "true", matchIfMissing = true)
public class ReservationExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpirationScheduler.class);

    private final ReservationService reservationService;

    public ReservationExpirationScheduler(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /**
     * fixedDelayString plutot que fixedRateString : on compte l'intervalle a
     * partir de la fin du balayage precedent, ce qui evite d'en empiler
     * plusieurs si l'un d'eux traine.
     */
    @Scheduled(fixedDelayString = "${app.reservation.expiration.intervalle-ms:900000}",
            initialDelayString = "${app.reservation.expiration.delai-initial-ms:60000}")
    @Transactional
    public void expirerLesReservationsEchues() {
        int expirees = reservationService.expirerLesReservationsEchues();
        if (expirees > 0) {
            log.info("RG-04 : {} reservation(s) passee(s) en EXPIREE.", expirees);
        }
    }
}
