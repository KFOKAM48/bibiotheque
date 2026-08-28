/**
 * Modèle de sortie pour une réservation.
 * Correspond à ReservationOutputDTO du backend.
 */
export class Reservation {
    reservationId: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    dateReservation: Date;
    dateExpiration: Date;
    statut: StatutReservation;
}

/**
 * Énumération des statuts possibles pour une réservation.
 * Doit correspondre à l'enum Java StatutReservation.
 */
export enum StatutReservation {
    EN_ATTENTE = 'EN_ATTENTE',
    DISPONIBLE = 'DISPONIBLE',
    ANNULEE = 'ANNULEE',
    EXPIREE = 'EXPIREE',
    HONOREE = 'HONOREE'
}
