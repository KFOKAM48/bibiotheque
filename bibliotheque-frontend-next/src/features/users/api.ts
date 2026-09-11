import { http } from "@/core/http";
import type { CreateUserPayload, User } from "@/core/types/api";

/**
 * Gestion des utilisateurs (réservé au rôle Admin — géré côté backend).
 * Attention : GET /admin/users renvoie le hash bcrypt (`password`) ;
 * le type ci-dessous ne l'expose pas pour éviter tout affichage accidentel.
 */
export const usersApi = {
  list: () => http.get<User[]>("/admin/users"),
  getById: (userId: number) => http.get<User>(`/admin/users/${userId}`),
  create: (payload: CreateUserPayload) =>
    http.post<User>("/admin/users", payload),
  update: (userId: number, payload: Partial<CreateUserPayload>) =>
    http.put<User>(`/admin/users/${userId}`, payload),
};
