/**
 * Client HTTP central — la SEULE porte d'entrée vers l'API.
 *
 * Intercepteurs :
 *  - requête  : ajoute `Authorization: Bearer <token>` (sauf endpoints publics)
 *  - réponse  : retries les erreurs réseau (idempotent, optionnel), normalise
 *               toutes les erreurs en `ApiError`, et en cas de 401 vide la
 *               session puis émet un événement pour rediriger vers /login.
 */
import axios, {
  type AxiosError,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig,
} from "axios";

import { env } from "@/core/config/env";
import { toApiError } from "@/core/http/errors";
import { clearSession, getSession } from "@/core/lib/auth-storage";

/** Étendu : permet de marquer un endpoint comme public (sans header Bearer). */
declare module "axios" {
  export interface AxiosRequestConfig {
    skipAuth?: boolean;
  }
}

/** Événement window émis quand le serveur répond 401 (session expirée). */
export const AUTH_UNAUTHORIZED_EVENT = "bibliotheque:unauthorized";

const IDEMPOTENT_METHODS = new Set(["get", "put", "patch", "delete"]);

export const httpClient = axios.create({
  baseURL: env.apiUrl,
  timeout: env.requestTimeoutMs,
  headers: { "Content-Type": "application/json" },
});

// ───────────────────────── Intercepteur requête ─────────────────────────

httpClient.interceptors.request.use((config) => {
  if (!config.skipAuth) {
    const token = getSession()?.token;
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

// ───────────────────────── Intercepteur réponse ─────────────────────────

httpClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const config = error.config as
      | (InternalAxiosRequestConfig & { __retryCount?: number })
      | undefined;

    // 1) Nouvelle tentative automatique (réseau/timeout, méthodes idempotentes).
    if (
      env.maxRetries > 0 &&
      config &&
      config.method &&
      IDEMPOTENT_METHODS.has(config.method.toLowerCase()) &&
      !config.__retryCount
    ) {
      config.__retryCount = (config.__retryCount ?? 0) + 1;
      if (config.__retryCount <= env.maxRetries) {
        const code = error.response ? undefined : error.code;
        if (code === "ECONNABORTED" || !error.response) {
          return httpClient.request(config);
        }
      }
    }

    const apiError = toApiError(error);

    // 2) Session expirée : on purge et on prévient l'application.
    if (apiError.code === "UNAUTHORIZED" && !config?.skipAuth) {
      clearSession();
      if (typeof window !== "undefined") {
        window.dispatchEvent(new Event(AUTH_UNAUTHORIZED_EVENT));
      }
    }

    return Promise.reject(apiError);
  },
);

// ───────────────────────── Helpers typés ─────────────────────────

type RequestOptions = AxiosRequestConfig;

async function request<T>(config: RequestOptions): Promise<T> {
  const response = await httpClient.request<T>(config);
  return response.data;
}

/** API typée : chaque méthode retourne directement le corps de la réponse. */
export const http = {
  get: <T>(url: string, config: RequestOptions = {}) =>
    request<T>({ ...config, method: "GET", url }),

  post: <T>(url: string, data?: unknown, config: RequestOptions = {}) =>
    request<T>({ ...config, method: "POST", url, data }),

  put: <T>(url: string, data?: unknown, config: RequestOptions = {}) =>
    request<T>({ ...config, method: "PUT", url, data }),

  patch: <T>(url: string, data?: unknown, config: RequestOptions = {}) =>
    request<T>({ ...config, method: "PATCH", url, data }),

  delete: <T>(url: string, config: RequestOptions = {}) =>
    request<T>({ ...config, method: "DELETE", url }),
};

