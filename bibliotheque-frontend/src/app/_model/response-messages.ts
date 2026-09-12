import { HttpErrorResponse } from '@angular/common/http';

/**
 * Construction d'une clé de message à partir de la méthode HTTP, de l'URL
 * (normalisée) et du statut.
 */
function keyFor(method: string, url: string, status: number): string {
  return `${method.toUpperCase()} ${normalizeUrl(url)} ${status}`;
}

/**
 * Normalise une URL pour n'en garder que le chemin, et remplace les segments
 * numériques (identifiants) par {id} afin qu'un même message serve pour toutes
 * les routes du même type (ex : PUT /admin/books/{id}).
 */
function normalizeUrl(url: string): string {
  let path = url;
  try {
    path = new URL(url, window.location.origin).pathname;
  } catch {
    // URL déjà relative ou invalide : on la conserve telle quelle
  }
  return path.replace(/\/\d+(\/|$)/g, '/{id}$1');
}

/** Messages de succès à afficher pour les opérations qui modifient des données. */
const SUCCESS_MESSAGES: Record<string, string> = {
  'POST /authenticate 200': 'Connexion réussie.',
  'POST /admin/books 200': 'Livre ajouté avec succès.',
  'PUT /admin/books/{id} 200': 'Livre modifié avec succès.',
  'DELETE /admin/books/{id} 200': 'Livre supprimé avec succès.',
  'POST /admin/users 200': 'Utilisateur créé avec succès.',
  'PUT /admin/users/{id} 200': 'Utilisateur modifié avec succès.',
  'POST /api/reservations 201': 'Réservation enregistrée.',
  'PATCH /api/reservations/{id}/annuler 200': 'Réservation annulée.',
  'PUT /borrow 200': 'Livre retourné avec succès.'
};

/**
 * Retourne le message de succès à afficher pour une requête aboutie (2xx),
 * ou null si aucun message spécifique n'est défini.
 */
export function getSuccessMessage(method: string, url: string, status: number): string | null {
  return SUCCESS_MESSAGES[keyFor(method, url, status)] ?? null;
}

const AUTHENTICATE_PATH = '/authenticate';

/** Messages d'erreur pour la page de connexion (le backend n'y renvoie pas de corps exploitable). */
const AUTH_ERROR_MESSAGES: Record<number, string> = {
  400: 'Requête de connexion invalide.',
  401: "Nom d'utilisateur ou mot de passe incorrect.",
  403: 'Compte désactivé ou accès refusé.',
  500: 'Échec de la connexion. Vérifiez vos identifiants et réessayez.'
};

/** Messages d'erreur génériques par code HTTP. */
const GENERIC_ERROR_MESSAGES: Record<number, string> = {
  0: 'Impossible de contacter le serveur. Vérifiez que le backend est démarré puis réessayez.',
  400: 'La requête est invalide. Vérifiez les informations envoyées.',
  401: 'Votre session a expiré. Veuillez vous reconnecter.',
  403: "Vous n'avez pas les droits nécessaires pour effectuer cette action.",
  404: 'Élément introuvable : il a peut-être été supprimé.',
  409: 'Cette action est refusée par les règles de gestion de la bibliothèque.',
  422: 'Les données envoyées sont invalides.',
  500: 'Erreur interne du serveur. Veuillez réessayer plus tard.',
  502: 'Le serveur est temporairement indisponible. Veuillez réessayer plus tard.',
  503: 'Le serveur est temporairement indisponible. Veuillez réessayer plus tard.',
  504: 'Le serveur met trop de temps à répondre. Veuillez réessayer.'
};

/**
 * Résout le message d'erreur destiné à l'utilisateur à partir de la réponse HTTP :
 * 1. serveur injoignable (statut 0) ;
 * 2. messages spécifiques à la page de connexion ;
 * 3. messages génériques pour les problèmes de session / droits ;
 * 4. message métier renvoyé par le backend (ex : règles de réservation RG-*) ;
 * 5. message générique selon le statut HTTP.
 */
export function resolveErrorMessage(error: HttpErrorResponse, method = 'GET'): string {
  const url = error.url ?? '';
  const status = error.status;

  if (status === 0) {
    return GENERIC_ERROR_MESSAGES[0];
  }

  if (method.toUpperCase() === 'POST' && normalizeUrl(url) === AUTHENTICATE_PATH) {
    return AUTH_ERROR_MESSAGES[status] ?? 'Impossible de se connecter. Veuillez réessayer.';
  }

  if (status === 401) {
    return GENERIC_ERROR_MESSAGES[401];
  }
  if (status === 403) {
    return GENERIC_ERROR_MESSAGES[403];
  }

  const backendMessage = extractBackendMessage(error.error);
  if (backendMessage) {
    return backendMessage;
  }

  return GENERIC_ERROR_MESSAGES[status] ?? `Erreur inattendue (${status}). Veuillez réessayer.`;
}

/**
 * Extrait le message d'erreur du corps de réponse renvoyé par le backend :
 * corps texte brut, ou JSON contenant un champ `message` (ou `error` pour les
 * erreurs Spring Boot par défaut).
 */
export function extractBackendMessage(body: unknown): string | null {
  if (body === null || body === undefined) {
    return null;
  }
  if (typeof body === 'string') {
    const trimmed = body.trim();
    return trimmed.length > 0 ? trimmed : null;
  }
  if (typeof body === 'object') {
    const candidate = body as { message?: unknown; error?: unknown };
    if (typeof candidate.message === 'string' && candidate.message.trim()) {
      return candidate.message.trim();
    }
    if (typeof candidate.error === 'string' && candidate.error.trim()) {
      return candidate.error.trim();
    }
  }
  return null;
}

/** Extrait la règle métier éventuellement renvoyée par le backend (ex : RG-03). */
export function extractErrorRule(body: unknown): string | undefined {
  if (body !== null && typeof body === 'object') {
    const rule = (body as { rule?: unknown }).rule;
    return typeof rule === 'string' ? rule : undefined;
  }
  return undefined;
}
