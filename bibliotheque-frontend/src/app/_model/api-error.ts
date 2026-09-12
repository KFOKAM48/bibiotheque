import { HttpErrorResponse } from '@angular/common/http';

/**
 * En-tête interne ajouté par les services dont le composant affiche lui-même
 * l'erreur (ex : alerte avec bouton « Réessayer »). Quand il est présent,
 * l'intercepteur ne déclenche pas de toast global.
 *
 * Cet en-tête est retiré de la requête avant son envoi afin de ne pas
 * déclencher de pré-vol CORS côté navigateur.
 */
export const SILENT_ERROR_HEADER = 'X-Silent-Error';

/** Erreur normalisée remontée aux composants par l'intercepteur HTTP. */
export interface ApiError {
  /** Code HTTP (0 = serveur injoignable / problème réseau ou CORS). */
  status: number;
  /** Message lisible destiné à l'utilisateur. */
  message: string;
  /** Règle métier éventuellement renvoyée par le backend (ex : RG-01). */
  rule?: string;
  /** Erreur HTTP d'origine (pour le débogage). */
  original: HttpErrorResponse;
}
