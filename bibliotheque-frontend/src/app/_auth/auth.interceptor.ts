import { HttpErrorResponse, HttpEvent, HttpHandler, HttpInterceptor, HttpRequest, HttpResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, throwError } from 'rxjs';
import { catchError, tap } from 'rxjs/operators';
import { ApiError, SILENT_ERROR_HEADER } from '../_model/api-error';
import { extractErrorRule, getSuccessMessage, resolveErrorMessage } from '../_model/response-messages';
import { NotificationService } from '../_service/notification.service';
import { UserAuthService } from '../_service/user-auth.service';

/** Requêtes qui ne déclenchent jamais de toast de succès (lectures). */
const READ_METHODS = new Set(['GET', 'HEAD', 'OPTIONS']);

@Injectable()
export class AuthInterceptor implements HttpInterceptor {
  constructor(
    private userAuthService: UserAuthService,
    private router: Router,
    private notification: NotificationService
  ) {}

  intercept(req: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    // Requêtes publiques (ex : login) : le composant gère lui-même les messages.
    if (req.headers.get('No-Auth') === 'True') {
      return next.handle(req.clone());
    }

    const silentError = req.headers.get(SILENT_ERROR_HEADER) === 'true';
    const authenticated = this.withAuthHeaders(req);

    return next.handle(authenticated).pipe(
      // Succès : feedback uniquement pour les opérations qui modifient des données.
      tap((event) => {
        if (event instanceof HttpResponse && !READ_METHODS.has(authenticated.method)) {
          const message = this.successMessage(authenticated, event);
          if (message) {
            this.notification.success(message);
          }
        }
      }),
      catchError((error: HttpErrorResponse) => {
        const apiError = this.toApiError(error, authenticated.method, silentError);
        return throwError(() => apiError);
      })
    );
  }

  /**
   * Ajoute le jeton JWT à la requête et retire l'en-tête interne
   * de gestion des erreurs (pour éviter un pré-vol CORS inutile).
   */
  private withAuthHeaders(request: HttpRequest<unknown>): HttpRequest<unknown> {
    let headers = request.headers;
    if (headers.has(SILENT_ERROR_HEADER)) {
      headers = headers.delete(SILENT_ERROR_HEADER);
    }
    const token = this.userAuthService.getToken();
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }
    return request.clone({ headers });
  }

  /**
   * Message de succès : message personnalisé de la route, ou corps texte
   * renvoyé par le backend (ex : message d'emprunt de /borrow).
   */
  private successMessage(req: HttpRequest<unknown>, event: HttpResponse<unknown>): string | null {
    const message = getSuccessMessage(req.method, req.urlWithParams || req.url, event.status);
    if (message) {
      return message;
    }
    const body = event.body;
    if (body !== null && body !== undefined && typeof body === 'string' && body.trim()) {
      return body.trim();
    }
    return null;
  }

  /**
   * Normalise l'erreur HTTP : redirections liées à l'authentification,
   * résolution du message utilisateur et toast global (sauf demande silencieuse).
   */
  private toApiError(error: HttpErrorResponse, method: string, silentError: boolean): ApiError {
    if (error.status === 401) {
      // Session invalide ou expirée : on nettoie le stockage puis on redirige vers la connexion.
      this.userAuthService.clear();
      this.router.navigate(['/login']);
    } else if (error.status === 403) {
      this.router.navigate(['/forbidden']);
    }

    const message = resolveErrorMessage(error, method);

    // Le composant affiche sa propre erreur (ex : alerte avec « Réessayer »).
    if (!silentError) {
      this.notification.error(message);
    }

    return {
      status: error.status,
      message,
      rule: extractErrorRule(error.error),
      original: error
    };
  }
}
