export class ReservationRequest {
    livreId: number;
    adherentId: number;
}

export class ReservationResponse {
    id: number;
    livreId: number;
    livreNom: string;
    adherentId: number;
    adherentNom: string;
    dateReservation: Date;
    dateExpiration: Date;
    statut: string;
}

export const STATUTS_RESERVATION: string[] = [
    'EN_ATTENTE',
    'DISPONIBLE',
    'ANNULEE',
    'EXPIREE',
    'HONOREE'
];
