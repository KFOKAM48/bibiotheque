export class Reservation {
    reservationId: number;
    livre: any;
    adherent: any;
    dateReservation: Date;
    dateExpiration: Date;
    statut: string;
}

export class ReservationRequest {
    livreId: number;
    adherentId: number;
}
