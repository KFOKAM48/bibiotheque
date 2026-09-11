// Miroir du module Reservation cote backend.
//
// Les noms de champs reproduisent exactement ceux de ReservationResponse
// (entity/ReservationResponse.java) : toute divergence se traduirait par des
// colonnes vides, sans erreur ni a la compilation ni a l'execution.

/** Reprend l'enumeration ReservationStatut du backend, dans le meme ordre. */
export type ReservationStatut =
  | 'EN_ATTENTE'
  | 'DISPONIBLE'
  | 'ANNULEE'
  | 'EXPIREE'
  | 'HONOREE';

/** Alimente le filtre de la liste. `TOUS` n'envoie aucun parametre au serveur. */
export const STATUTS: ReservationStatut[] = [
  'EN_ATTENTE',
  'DISPONIBLE',
  'ANNULEE',
  'EXPIREE',
  'HONOREE',
];

/**
 * RG-05 : seules ces deux valeurs autorisent l'annulation.
 *
 * Source unique de la regle cote client : le template lit cette constante au
 * lieu de recopier les deux libelles, de sorte qu'ils ne puissent pas diverger
 * de la regle appliquee par le serveur.
 */
export const STATUTS_ANNULABLES: ReservationStatut[] = ['EN_ATTENTE', 'DISPONIBLE'];

/** Libelles affiches, separes des valeurs transmises au serveur. */
export const LIBELLES_STATUT: Record<ReservationStatut, string> = {
  EN_ATTENTE: 'En attente',
  DISPONIBLE: 'Disponible',
  ANNULEE: 'Annulée',
  EXPIREE: 'Expirée',
  HONOREE: 'Honorée',
};

/** Valeur du filtre : un statut, ou l'absence de filtre. */
export type FiltreStatut = ReservationStatut | 'TOUS';

export interface Reservation {
  reservationId: number;
  livreId: number;
  livreNom: string;
  adherentId: number;
  adherentNom: string;
  // Chaines ISO 8601 et non Date : c'est ce que le JSON transporte
  // ("2026-08-28T11:04:20.165Z"). Le DatePipe les accepte telles quelles.
  dateReservation: string;
  dateExpiration: string;
  statut: ReservationStatut;
}

/**
 * Corps du POST : le serveur impose lui-meme statut et dates.
 *
 * `adherentId` est facultatif, et c'est le point important de la seance 4
 * (RS-04). Un adherent ne l'envoie pas : le backend lit son identite dans le
 * jeton. Seul un bibliothecaire le renseigne, pour reserver au nom de quelqu'un
 * d'autre. Un adherent qui y mettrait l'identifiant d'un tiers recevrait 403 —
 * ce champ n'est donc jamais ce qui decide de l'identite, cote serveur.
 */
export interface ReservationRequest {
  livreId: number;
  adherentId?: number;
}
