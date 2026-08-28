import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Reservation } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";

  constructor(private httpClient: HttpClient) { }

  getReservations(statut?: string): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params });
  }

  getReservationsByAdherent(adherentId: number, statut?: string): Observable<Reservation[]> {
    let params = new HttpParams();
    params = params.set('adherentId', adherentId.toString());
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params });
  }

  createReservation(livreId: number, adherentId: number): Observable<Reservation> {
    const body = { livreId, adherentId };
    return this.httpClient.post<Reservation>(`${this.baseURL}`, body);
  }

  cancelReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
  }
}
