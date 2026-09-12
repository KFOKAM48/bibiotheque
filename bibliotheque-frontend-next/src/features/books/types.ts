import { z } from "zod";

export type { Book, BookPayload } from "@/core/types/api";

/** Schéma de validation du formulaire livre (création & édition). */
export const bookFormSchema = z.object({
  bookName: z.string().min(1, "Le titre est obligatoire."),
  bookAuthor: z.string().min(1, "L'auteur est obligatoire."),
  bookGenre: z.string().min(1, "Le genre est obligatoire."),
  noOfCopies: z.coerce
    .number({ message: "Le nombre d'exemplaires est invalide." })
    .int("Le nombre d'exemplaires doit être un entier.")
    .min(0, "Le nombre d'exemplaires ne peut pas être négatif."),
});

export type BookFormValues = z.infer<typeof bookFormSchema>;