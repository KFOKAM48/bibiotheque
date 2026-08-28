import { StatutReservation } from './statut-reservation';

export interface Reservation {
  id?: number;
  livreId: number;
  livreTitre: string;
  adherentId: number;
  adherentNom: string;
  dateReservation: Date;
  dateExpiration: Date;
  statut: StatutReservation;
}

export interface ReservationRequest {
  livreId: number;
  adherentId: number;
}
