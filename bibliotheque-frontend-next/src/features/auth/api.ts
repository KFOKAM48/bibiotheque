import { http } from "@/core/http";
import type { AuthResponse, LoginPayload } from "@/core/types/api";

/**
 * Endpoints d'authentification.
 * `/authenticate` est public : on passe `skipAuth` pour ne pas envoyer
 * d'en-tête Authorization (ni déclencher le traitement 401 global).
 */
export const authApi = {
  login: (payload: LoginPayload) =>
    http.post<AuthResponse>("/authenticate", payload, { skipAuth: true }),
};
