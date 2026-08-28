// src/app/_model/reservation.ts

export class Reservation {
    id: number;
    livreTitre: string;
    livreAuteur: string;
    adherentNom: string;
    dateReservation: Date;
    dateExpiration: Date;
    statut: string; // EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE
}
