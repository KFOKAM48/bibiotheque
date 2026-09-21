import { Injectable } from '@angular/core';
import { TranslationService } from './translation.service';

@Injectable({
  providedIn: 'root'
})
export class ErrorMessageService {

  constructor(private translate: TranslationService) { }

  /**
   * Convertit une erreur HTTP en message lisible pour l'utilisateur.
   *
   * - Backend injoignable (status 0) → message explicite « serveur injoignable »
   * - Message renvoyé par le backend (err.error.message / err.error) → affiché tel quel
   * - Sinon → message de repli fourni par l'appelant
   */
  fromHttp(error: any, fallback: string): string {
    if (!error) {
      return fallback;
    }

    // Erreur réseau : backend arrêté, CORS bloqué, hors-ligne…
    if (typeof error.status === 'number' && error.status === 0) {
      return this.translate.t('errors.serverUnreachable');
    }

    // Message métier renvoyé par le backend (GlobalExceptionHandler → { status, error, message })
    const body = error.error;
    const serverMessage =
      (body && typeof body === 'object' && (body.message || body.error)) ||
      (typeof body === 'string' && body.trim() ? body : null);

    if (serverMessage) {
      return serverMessage;
    }

    return fallback;
  }
}
