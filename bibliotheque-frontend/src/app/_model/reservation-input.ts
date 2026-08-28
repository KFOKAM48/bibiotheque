/**
 * Modèle d'entrée pour la création d'une réservation.
 * Correspond à ReservationInputDTO du backend.
 *
 * Le client n'envoie que livreId et adherentId.
 * Tout le reste (dateReservation, dateExpiration, statut)
 * est déterminé par le serveur.
 */
export class ReservationInput {
    livreId: number;
    adherentId: number;
}
