import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Reservation, ReservationCreateRequest, ReservationStatus } from '../_model/reservation';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ReservationService {
  private readonly baseUrl = environment.api.reservations;

  constructor(private http: HttpClient) {}

  getReservations(statut?: ReservationStatus): Observable<Reservation[]> {
    const params = statut ? new HttpParams().set('statut', statut) : undefined;
    return this.http.get<Reservation[]>(this.baseUrl, { params });
  }

  create(reservation: ReservationCreateRequest): Observable<Reservation> {
    return this.http.post<Reservation>(this.baseUrl, reservation);
  }

  cancel(id: number): Observable<Reservation> {
    return this.http.patch<Reservation>(`${this.baseUrl}/${id}/annuler`, {});
  }
}
