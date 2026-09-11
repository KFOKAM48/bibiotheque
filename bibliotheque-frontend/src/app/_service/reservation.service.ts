import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";

  constructor(private httpClient: HttpClient) { }

  getReservationsList(): Observable<any[]> {
    return this.httpClient.get<any[]>(`${this.baseURL}`);
  }

  creerReservation(livreId: number, adherentId: number): Observable<any> {
    return this.httpClient.post<any>(`${this.baseURL}`, { livreId, adherentId });
  }

  annulerReservation(id: number): Observable<any> {
    return this.httpClient.patch<any>(`${this.baseURL}/${id}/annuler`, {});
  }
}