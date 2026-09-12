import { http } from "@/core/http";
import type {
  Reservation,
  ReservationFilters,
  ReservationRequest,
} from "@/core/types/api";

/** Ne garde que les filtres réellement renseignés (évite `statut=` vide). */
function cleanFilters(filters?: ReservationFilters): ReservationFilters | undefined {
  if (!filters) return undefined;
  const cleaned: ReservationFilters = {};
  if (filters.statut) cleaned.statut = filters.statut;
  if (filters.adherentId !== undefined && filters.adherentId !== null) {
    cleaned.adherentId = filters.adherentId;
  }
  return Object.keys(cleaned).length > 0 ? cleaned : undefined;
}

/**
 * Réservations de livres indisponibles.
 * Les dates (`dateReservation`, `dateExpiration`) arrivent en millisecondes epoch.
 */
export const reservationsApi = {
  list: (filters?: ReservationFilters) =>
    http.get<Reservation[]>("/api/reservations", {
      params: cleanFilters(filters),
    }),
  getById: (id: number) => http.get<Reservation>(`/api/reservations/${id}`),
  create: (payload: ReservationRequest) =>
    http.post<Reservation>("/api/reservations", payload),
  annuler: (id: number) =>
    http.patch<Reservation>(`/api/reservations/${id}/annuler`, {}),
  remove: (id: number) => http.delete<void>(`/api/reservations/${id}`),
};
