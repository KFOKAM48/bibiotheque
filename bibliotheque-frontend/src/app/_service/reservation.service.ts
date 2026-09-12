import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { SILENT_ERROR_HEADER } from '../_model/api-error';
import { Reservation } from '../_model/reservation';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = `${environment.apiUrl}api/reservations`;

  constructor(private httpClient: HttpClient) { }

  /**
   * Liste des réservations. La page affiche elle-même l'erreur dans une alerte
   * avec bouton « Réessayer » : on demande donc à l'intercepteur de ne pas
   * déclencher de toast global (en-tête interne, retiré avant l'envoi).
   */
  getReservations(statut?: string, adherentId?: number): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut && statut !== 'TOUS') {
      params = params.set('statut', statut);
    }
    if (adherentId) {
      params = params.set('adherentId', adherentId.toString());
    }
    const headers = new HttpHeaders({ [SILENT_ERROR_HEADER]: 'true' });
    return this.httpClient.get<Reservation[]>(`${this.baseURL}`, { params, headers });
  }

  createReservation(livreId: number, adherentId: number): Observable<Reservation> {
    const headers = new HttpHeaders({ [SILENT_ERROR_HEADER]: 'true' });
    return this.httpClient.post<Reservation>(`${this.baseURL}`, { livreId, adherentId }, { headers });
  }

  cancelReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
  }
}
