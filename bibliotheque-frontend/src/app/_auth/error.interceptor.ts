import { Injectable } from '@angular/core';
import { HttpInterceptor, HttpRequest, HttpHandler, HttpEvent, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';

@Injectable()
export class ErrorInterceptor implements HttpInterceptor {

  constructor(
    private router: Router,
    private userAuthService: UserAuthService
  ) {}

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // Skip interceptor for login request
    if (req.headers.get('No-Auth') === 'True') {
      return next.handle(req).pipe(
        catchError((error: HttpErrorResponse) => {
          let message = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
          if (error.status === 0) {
            message = 'Impossible de contacter le serveur. Le backend est-il démarré ?';
          } else if (error.status === 401) {
            message = 'Identifiants incorrects.';
          } else if (error.status === 404) {
            message = 'Ressource introuvable.';
          } else if (error.status >= 500) {
            message = 'Erreur serveur. Réessayez plus tard.';
          }
          return throwError({ status: error.status, message });
        })
      );
    }

    return next.handle(req).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 0) {
          // Backend is down
          this.router.navigate(['/login'], {
            queryParams: { error: 'serveur' }
          });
        } else if (error.status === 401) {
          this.userAuthService.clear();
          this.router.navigate(['/login'], {
            queryParams: { error: 'session' }
          });
        } else if (error.status === 403) {
          this.router.navigate(['/forbidden']);
        }
        return throwError(error);
      })
    );
  }
}
