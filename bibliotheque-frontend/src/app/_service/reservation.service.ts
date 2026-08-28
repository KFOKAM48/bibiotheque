import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Reservation, ReservationRequest } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = 'http://localhost:8080/api/reservations';

  constructor(private httpClient: HttpClient) { }

  getReservations(statut?: string, adherentId?: number): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut && statut !== 'TOUS') {
      params = params.set('statut', statut);
    }
    if (adherentId) {
      params = params.set('adherentId', adherentId.toString());
    }
    return this.httpClient.get<Reservation[]>(this.baseURL, { params })
      .pipe(catchError(this.handleError));
  }

  createReservation(request: ReservationRequest): Observable<Reservation> {
    return this.httpClient.post<Reservation>(this.baseURL, request)
      .pipe(catchError(this.handleError));
  }

  cancelReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {})
      .pipe(catchError(this.handleError));
  }

  deleteReservation(id: number): Observable<void> {
    return this.httpClient.delete<void>(`${this.baseURL}/${id}`)
      .pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    let message = 'Une erreur inconnue est survenue.';

    if (error.error) {
      // Backend returns JSON: { timestamp, status, error, message, path }
      if (typeof error.error === 'object' && error.error.message) {
        message = error.error.message;
      } else if (typeof error.error === 'string') {
        // Try to parse as JSON
        try {
          const parsed = JSON.parse(error.error);
          if (parsed.message) {
            message = parsed.message;
          }
        } catch (e) {
          message = error.error;
        }
      }
    } else if (error.message) {
      message = error.message;
    }

    return throwError({ status: error.status, message });
  }
}
