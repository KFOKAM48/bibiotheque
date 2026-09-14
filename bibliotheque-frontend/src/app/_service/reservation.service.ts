import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Reservation, ReservationRequest } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";

  constructor(private httpClient: HttpClient) { }

  getReservationsList(): Observable<Reservation[]> {
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`);
  }

  getReservationsByStatut(statut: string): Observable<Reservation[]> {
    return this.httpClient.get<Reservation[]>(`${this.baseURL}?statut=${statut}`);
  }

  createReservation(reservation: ReservationRequest): Observable<Object> {
    return this.httpClient.post(`${this.baseURL}`, reservation);
  }

  annulerReservation(id: number): Observable<Object> {
    return this.httpClient.patch(`${this.baseURL}/${id}/annuler`, {});
  }
}
