export type StatutReservation =
  | 'EN_ATTENTE'
  | 'DISPONIBLE'
  | 'ANNULEE'
  | 'EXPIREE'
  | 'HONOREE';

export class ReservationDTO {
  id: number;
  livreId: number;
  livreNom: string;
  adherentId: number;
  adherentUsername: string;
  dateReservation: string;
  dateExpiration: string;
  statut: StatutReservation;
}

export class ReservationCreateDTO {
  livreId: number;
  adherentId: number;
}
