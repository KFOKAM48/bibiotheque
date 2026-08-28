import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CompteurReservations, Reservation, ReservationRequest } from '../_model/reservation';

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

  getCompteursReservationsActives(): Observable<CompteurReservations[]> {
    return this.httpClient.get<CompteurReservations[]>(`${this.baseURL}/compteurs`);
  }

  createReservation(reservation: ReservationRequest): Observable<Reservation> {
    return this.httpClient.post<Reservation>(`${this.baseURL}`, reservation);
  }

  cancelReservation(reservationId: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${reservationId}/annuler`, {});
  }
}
