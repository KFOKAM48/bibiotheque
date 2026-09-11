import { z } from "zod";

export type { User, Role, RoleName } from "@/core/types/api";

export const ROLES = [
  { value: "Admin", label: "Administrateur" },
  { value: "User", label: "Adhérent" },
] as const;

/**
 * Schéma unique du formulaire utilisateur.
 * Le mot de passe est requis à la création, ignoré à l'édition (contrôlé
 * dans le handler de soumission pour garder un seul type de formulaire).
 */
export const userFormSchema = z.object({
  name: z.string().min(1, "Le nom est obligatoire."),
  username: z.string().min(1, "L'identifiant est obligatoire."),
  password: z
    .string()
    .min(6, "Le mot de passe doit contenir au moins 6 caractères.")
    .optional(),
  role: z.enum(["Admin", "User"]),
});
export type UserFormValues = z.infer<typeof userFormSchema>;