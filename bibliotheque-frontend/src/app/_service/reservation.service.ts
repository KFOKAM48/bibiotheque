import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ReservationRequest, ReservationResponse } from '../_model/reservation';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = `${environment.apiUrl}/api/reservations`;

  constructor(private httpClient: HttpClient) { }

  getAll(statut?: string, adherentId?: number): Observable<ReservationResponse[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    if (adherentId) {
      params = params.set('adherentId', adherentId.toString());
    }
    return this.httpClient.get<ReservationResponse[]>(this.baseURL, { params });
  }

  getById(id: number): Observable<ReservationResponse> {
    return this.httpClient.get<ReservationResponse>(`${this.baseURL}/${id}`);
  }

  create(request: ReservationRequest): Observable<ReservationResponse> {
    return this.httpClient.post<ReservationResponse>(this.baseURL, request);
  }

  annuler(id: number): Observable<ReservationResponse> {
    return this.httpClient.patch<ReservationResponse>(`${this.baseURL}/${id}/annuler`, {});
  }

  delete(id: number): Observable<void> {
    return this.httpClient.delete<void>(`${this.baseURL}/${id}`);
  }
}
