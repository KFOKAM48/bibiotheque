import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Reservation, ReservationRequest } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";

  constructor(private httpClient: HttpClient) { }

  getReservationsList(statut?: string, adherentId?: number): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    if (adherentId) {
      params = params.set('adherentId', adherentId);
    }
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params: params });
  }

  createReservation(reservation: ReservationRequest): Observable<Reservation> {
    return this.httpClient.post<Reservation>(`${this.baseURL}`, reservation);
  }

  cancelReservation(reservationId: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${reservationId}/annuler`, {});
  }

  /**
   * Traduit une erreur HTTP en message affichable. Le message du serveur est toujours
   * privilégié : règle de gestion enfreinte (409) ou message de validation (400).
   * Le repli n'est utilisé que lorsque le corps de la réponse ne porte aucun message,
   * ce qui est le cas des 404 tant que server.error.include-message n'est pas activé.
   */
  getErrorMessage(error: HttpErrorResponse, notFoundMessage: string): string {
    if (error.status === 0) {
      return "Le serveur est injoignable. Vérifiez qu'il est démarré, puis réessayez.";
    }

    const body = error.error;
    if (body) {
      if (typeof body === 'string' && body.trim() !== '') {
        return body;
      }
      if (typeof body.message === 'string' && body.message.trim() !== '') {
        return body.message;
      }
      // 400 : un message de validation par champ manquant.
      if (error.status === 400 && typeof body === 'object') {
        const messages = Object.keys(body)
          .map(champ => body[champ])
          .filter(message => typeof message === 'string' && message.trim() !== '');
        if (messages.length > 0) {
          return messages.join(' ');
        }
      }
    }

    if (error.status === 404) {
      return notFoundMessage;
    }

    return `Le serveur a répondu une erreur ${error.status} (${error.statusText}).`;
  }
}
