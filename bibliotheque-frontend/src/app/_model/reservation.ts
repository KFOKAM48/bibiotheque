export class Reservation {
    id: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    dateReservation: string;
    dateExpiration: string;
    statut: string;
}

/**
 * Corps du POST /api/reservations : le serveur détermine les dates et le statut.
 */
export class ReservationRequest {
    livreId: number;
    adherentId: number;
}

/**
 * Réservations actives d'un adhérent rapportées au quota de la RG-03.
 */
export class CompteurReservations {
    adherentId: number;
    adherentNom: string;
    reservationsActives: number;
    quota: number;
}

/**
 * Valeurs de l'énumération StatutReservation du backend.
 */
export const STATUTS_RESERVATION = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

/**
 * RG-05 : seule une réservation EN_ATTENTE ou DISPONIBLE peut être annulée.
 */
export const STATUTS_ANNULABLES = ['EN_ATTENTE', 'DISPONIBLE'];
