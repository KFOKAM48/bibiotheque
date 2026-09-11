/**
 * Configuration centralisée de l'application.
 * Toute variable d'environnement utilisée doit être exposée ici, typée,
 * avec une valeur par défaut — jamais lue directement dans les features.
 */
export const env = {
  /** URL de base de l'API Spring Boot. */
  apiUrl: process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080",

  /** Délai maximal (ms) avant qu'une requête soit considérée en échec. */
  requestTimeoutMs: Number(process.env.NEXT_PUBLIC_REQUEST_TIMEOUT_MS ?? 15_000),

  /** Nombre de tentatives automatiques pour les requêtes idempotentes. */
  maxRetries: Number(process.env.NEXT_PUBLIC_MAX_RETRIES ?? 0),
} as const;
