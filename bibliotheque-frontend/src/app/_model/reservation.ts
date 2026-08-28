export class Reservation {
    id: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    adherentUsername: string;
    dateReservation: Date;
    dateExpiration: Date;
    statut: string;
}

export class ReservationRequest {
    livreId: number;
    adherentId: number;
}
