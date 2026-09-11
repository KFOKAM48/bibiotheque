import { z } from "zod";

import type { Borrow } from "@/core/types/api";

export type {
  Borrow,
  CreateBorrowPayload,
  ReturnBorrowPayload,
} from "@/core/types/api";

/** Emprunt enrichi pour l'affichage : noms du livre et de l'utilisateur. */
export interface BorrowViewRow extends Borrow {
  bookName: string;
  bookAuthor: string;
  userName: string;
}

/** Formulaire d'emprunt : sélection du livre (et de l'utilisateur si admin). */
export const borrowFormSchema = z.object({
  bookId: z.coerce.number({ message: "Choisissez un livre." }),
  userId: z.coerce.number().optional(),
});
export type BorrowFormValues = z.infer<typeof borrowFormSchema>;