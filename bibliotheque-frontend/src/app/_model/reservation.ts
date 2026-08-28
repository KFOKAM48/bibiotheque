export class Reservation {
    reservationId: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    dateReservation: string;
    dateExpiration: string;
    statut: string;
}

export class ReservationRequest {
    livreId: number;
    adherentId: number;
}
