import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ReservationDTO, ReservationCreateDTO } from '../_model/reservation';

@Injectable({
  providedIn: 'root',
})
export class ReservationService {
  private baseURL = 'http://localhost:8081/api/reservations';

  constructor(private httpClient: HttpClient) {}

  getReservations(statut?: string): Observable<ReservationDTO[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<ReservationDTO[]>(`${this.baseURL}`, { params });
  }

  createReservation(
    reservation: ReservationCreateDTO,
  ): Observable<ReservationDTO> {
    return this.httpClient.post<ReservationDTO>(`${this.baseURL}`, reservation);
  }

  cancelReservation(id: number): Observable<ReservationDTO> {
    return this.httpClient.patch<ReservationDTO>(
      `${this.baseURL}/${id}/annuler`,
      null,
    );
  }
}
