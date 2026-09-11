/**
 * Normalisation des erreurs API.
 *
 * Toute erreur sortant de notre client axios est convertie en `ApiError`
 * avec un code machine (`code`) et un message clair pour l'utilisateur.
 * Les composants n'ont plus qu'à afficher `error.message` ou tester `error.code`.
 */
import type { AxiosError } from "axios";

export type ApiErrorCode =
  | "NETWORK" // serveur injoignable / coupure réseau / CORS
  | "TIMEOUT"
  | "UNAUTHORIZED" // 401
  | "FORBIDDEN" // 403
  | "NOT_FOUND" // 404
  | "VALIDATION" // 400 / 422
  | "CONFLICT" // 409
  | "SERVER" // 5xx
  | "UNKNOWN";

/** Messages par défaut, clairs et actionnables, en français. */
const DEFAULT_MESSAGES: Record<ApiErrorCode, string> = {
  NETWORK:
    "Impossible de contacter le serveur. Vérifiez votre connexion internet ou que l'API est bien démarrée, puis réessayez.",
  TIMEOUT: "Le serveur met trop de temps à répondre. Réessayez dans un instant.",
  UNAUTHORIZED:
    "Votre session a expiré ou vos identifiants sont incorrects. Veuillez vous reconnecter.",
  FORBIDDEN:
    "Vous n'avez pas les droits nécessaires pour effectuer cette action.",
  NOT_FOUND: "La ressource demandée est introuvable.",
  VALIDATION:
    "Certaines données envoyées sont invalides. Vérifiez le formulaire et réessayez.",
  CONFLICT: "Cette action est impossible en l'état actuel des données.",
  SERVER:
    "Une erreur inattendue est survenue sur le serveur. Réessayez plus tard.",
  UNKNOWN: "Une erreur inattendue est survenue. Réessayez.",
};

export class ApiError extends Error {
  readonly code: ApiErrorCode;
  /** Statut HTTP d'origine (absent pour les erreurs réseau). */
  readonly status?: number;
  /** Message technique éventuellement fourni par le backend. */
  readonly serverMessage?: string;

  constructor(
    code: ApiErrorCode,
    options?: { status?: number; serverMessage?: string },
  ) {
    super(options?.serverMessage ?? DEFAULT_MESSAGES[code]);
    this.name = "ApiError";
    this.code = code;
    this.status = options?.status;
    this.serverMessage = options?.serverMessage;
  }

  get isNetworkError(): boolean {
    return this.code === "NETWORK" || this.code === "TIMEOUT";
  }
}

/** Extrait un message lisible depuis le corps d'erreur Spring (JSON ou texte). */
function extractServerMessage(payload: unknown): string | undefined {
  if (typeof payload === "string") return payload;
  if (payload && typeof payload === "object") {
    const obj = payload as Record<string, unknown>;
    const candidate = obj.message ?? obj.error ?? obj.detail;
    if (typeof candidate === "string" && candidate.trim().length > 0) {
      return candidate;
    }
  }
  return undefined;
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError;
}

/**
 * Convertit n'importe quelle erreur (axios ou autre) en `ApiError`.
 * C'est la seule passerelle entre axios et le reste de l'application.
 */
export function toApiError(error: unknown): ApiError {
  if (isApiError(error)) return error;

  // Erreur non liée à une requête HTTP (bug, code, ...) → inconnue.
  if (typeof error !== "object" || error === null || !("isAxiosError" in error)) {
    return new ApiError("UNKNOWN");
  }

  const axiosError = error as AxiosError;
  const status = axiosError.response?.status;
  const serverMessage = extractServerMessage(axiosError.response?.data);

  // Aucune réponse HTTP → problème de transport.
  if (!axiosError.response) {
    if (axiosError.code === "ECONNABORTED") {
      return new ApiError("TIMEOUT");
    }
    return new ApiError("NETWORK");
  }

  const codes: Partial<Record<number, ApiErrorCode>> = {
    400: "VALIDATION",
    401: "UNAUTHORIZED",
    403: "FORBIDDEN",
    404: "NOT_FOUND",
    409: "CONFLICT",
    422: "VALIDATION",
  };

  const code =
    (status !== undefined ? codes[status] : undefined) ??
    (status !== undefined && status >= 500 ? "SERVER" : "UNKNOWN");

  return new ApiError(code, { status, serverMessage });
}
