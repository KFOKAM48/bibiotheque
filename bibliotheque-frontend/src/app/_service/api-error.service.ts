import { HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ApiErrorService {
  private readonly messageSubject = new BehaviorSubject<string>('');
  readonly message$ = this.messageSubject.asObservable();

  show(error: HttpErrorResponse): void {
    if (error.status === 0) {
      this.messageSubject.next(`Le backend est inaccessible. Vérifiez qu’il est démarré sur ${environment.api.baseUrl}.`);
      return;
    }

    const backendMessage = typeof error.error === 'string'
      ? error.error
      : (error.error && typeof error.error === 'object' ? error.error.message : '');
    this.messageSubject.next(backendMessage || `Erreur serveur (${error.status}) : ${error.statusText || 'la demande a échoué.'}`);
  }

  clear(): void {
    this.messageSubject.next('');
  }
}
