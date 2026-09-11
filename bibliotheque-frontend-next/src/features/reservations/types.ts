import { z } from "zod";

export type {
  Reservation,
  ReservationRequest,
  ReservationFilters,
  ReservationStatut,
} from "@/core/types/api";
export { RESERVATION_STATUTS } from "@/core/types/api";

/** Libellés français des statuts. */
export const STATUT_LABELS: Record<string, string> = {
  EN_ATTENTE: "En attente",
  DISPONIBLE: "Disponible",
  ANNULEE: "Annulée",
  EXPIREE: "Expirée",
  HONOREE: "Honorée",
};

/** Formulaire de création d'une réservation. */
export const reservationFormSchema = z.object({
  livreId: z.coerce.number({ message: "Choisissez un livre." }),
  adherentId: z.coerce.number({ message: "Choisissez un adhérent." }).optional(),
});
export type ReservationFormValues = z.infer<typeof reservationFormSchema>;