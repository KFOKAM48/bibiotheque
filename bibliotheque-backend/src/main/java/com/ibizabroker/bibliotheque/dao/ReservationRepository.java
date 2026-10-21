package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository pour l'entité Reservation.
 * 
 * Fournit les opérations CRUD de base et les méthodes de recherche
 * nécessaires pour implémenter les règles de gestion.
 */
@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    /**
     * Liste les réservations d'un adhérent donné.
     * Utile pour afficher l'historique des réservations d'un utilisateur.
     * 
     * @param userId l'identifiant de l'adhérent
     * @return la liste des réservations de cet adhérent
     */
    List<Reservation> findByAdherentUserId(Integer userId);

    /**
     * Liste les réservations d'un livre donné.
     * Utile pour afficher l'historique des réservations d'un livre.
     * 
     * @param bookId l'identifiant du livre
     * @return la liste des réservations de ce livre
     */
    List<Reservation> findByLivreBookId(Integer bookId);

    /**
     * Liste les réservations par statut.
     * Utile pour filtrer les réservations (EN_ATTENTE, DISPONIBLE, etc.).
     * 
     * @param statut le statut recherché
     * @return la liste des réservations avec ce statut
     */
    List<Reservation> findByStatut(StatutReservation statut);

    /**
     * Liste les réservations d'un adhérent filtrées par statut.
     * Utile pour la requête GET /api/reservations?statut=X&adherentId=Y
     * 
     * @param statut le statut recherché
     * @param userId l'identifiant de l'adhérent
     * @return la liste des réservations correspondantes
     */
    List<Reservation> findByStatutAndAdherentUserId(StatutReservation statut, Integer userId);

    /**
     * Vérifie si une réservation active existe pour un livre et un adhérent donné.
     * Utilisé pour la règle de gestion RG-02 :
     * "Un adhérent ne peut avoir qu'une seule réservation active sur un même livre."
     * 
     * @param bookId l'identifiant du livre
     * @param userId l'identifiant de l'adhérent
     * @param statuts les statuts considérés comme "actifs" (EN_ATTENTE, DISPONIBLE)
     * @return Optional contenant la réservation si elle existe
     */
    Optional<Reservation> findByLivreBookIdAndAdherentUserIdAndStatutIn(
            Integer bookId, 
            Integer userId, 
            List<StatutReservation> statuts
    );

    /**
     * Compte les réservations actives d'un adhérent.
     * Utilisé pour la règle de gestion RG-03 :
     * "Un adhérent ne peut pas dépasser 3 réservations actives simultanées."
     * 
     * @param userId l'identifiant de l'adhérent
     * @param statuts les statuts considérés comme "actifs" (EN_ATTENTE, DISPONIBLE)
     * @return le nombre de réservations actives
     */
    long countByAdherentUserIdAndStatutIn(
            Integer userId, 
            List<StatutReservation> statuts
    );
}
