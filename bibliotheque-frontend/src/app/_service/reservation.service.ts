
import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Reservation, ReservationCreate } from '../_model/reservation';
import { environment } from 'src/environments/environment.prod';
 
@Injectable({
  providedIn: 'root'
})
export class ReservationService {
 
  private baseURL = environment.apiUrl + "/api/reservations";
 
  constructor(private httpClient: HttpClient) { }
 
  // GET /api/reservations?statut=...  (statut est optionnel : "tous" = pas de parametre)
  getReservations(statut?: string): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params });
  }
 
  // POST /api/reservations
  createReservation(reservation: ReservationCreate): Observable<Reservation> {
    return this.httpClient.post<Reservation>(`${this.baseURL}`, reservation);
  }
 
  // PATCH /api/reservations/{id}/annuler
  cancelReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
  }
}
 
