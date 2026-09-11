// src/app/_service/reservation.service.ts

import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Reservation } from '../_model/reservation';
import { ReservationRequest } from '../_model/reservation-request';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  // URL de base pour les réservations (comme les autres services)
  private baseURL = `${environment.apiUrl}/api/reservations`;

  constructor(private httpClient: HttpClient) { }

  // 1. Créer une réservation (POST)
  creerReservation(reservation: ReservationRequest ): Observable<any> {
    return this.httpClient.post(`${this.baseURL}`, reservation);
  }

  // 2. Lister les réservations (GET) avec filtres optionnels
  getReservations(statut?: string, adherentId?: number): Observable<Reservation[]> {
    let params = new HttpParams();

    if (statut) {
      params = params.set('statut', statut);
    }
    if (adherentId) {
      params = params.set('adherentId', adherentId.toString());
    }

    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params });
  }

  // 3. Consulter une réservation par ID (GET)
  getReservationById(id: number): Observable<Reservation> {
    return this.httpClient.get<Reservation>(`${this.baseURL}/${id}`);
  }

  // 4. Annuler une réservation (PATCH)
  annulerReservation(id: number): Observable<any> {
    return this.httpClient.patch(`${this.baseURL}/${id}/annuler`, {});
  }

  // 5. Supprimer une réservation (DELETE)
  supprimerReservation(id: number): Observable<any> {
    return this.httpClient.delete(`${this.baseURL}/${id}`);
  }
}
