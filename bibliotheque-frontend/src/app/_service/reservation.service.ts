import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Reservation, ReservationRequest } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";

  requestHeader = new HttpHeaders(
    { 'No-Auth': 'True' }
  );

  constructor(private httpClient: HttpClient) { }

  createReservation(reservation: ReservationRequest): Observable<Reservation> {
    return this.httpClient.post<Reservation>(`${this.baseURL}`, reservation);
  }

  getReservationsList(adherentId?: number, statut?: string): Observable<Reservation[]> {
    let params = new HttpParams();
    if (adherentId) {
      params = params.set('adherentId', adherentId.toString());
    }
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params });
  }

  getReservationById(id: number): Observable<Reservation> {
    return this.httpClient.get<Reservation>(`${this.baseURL}/${id}`);
  }

  annulerReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
  }

  deleteReservation(id: number): Observable<void> {
    return this.httpClient.delete<void>(`${this.baseURL}/${id}`);
  }
}
