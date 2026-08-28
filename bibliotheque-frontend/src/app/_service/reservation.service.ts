import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Reservation } from '../_model/reservation';
import { ReservationInput } from '../_model/reservation-input';
import { Books } from '../_model/books';
import { Users } from '../_model/users';

@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  private baseURL = "http://localhost:8080/api/reservations";
  private booksURL = "http://localhost:8080/admin/books";
  private usersURL = "http://localhost:8080/admin/users";

  constructor(private httpClient: HttpClient) { }

  /**
   * Lister les réservations avec filtres optionnels.
   * @param statut filtre par statut (optionnel)
   * @param adherentId filtre par adhérent (optionnel)
   */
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

  /**
   * Consulter une réservation par son ID.
   * @param id identifiant de la réservation
   */
  getReservationById(id: number): Observable<Reservation> {
    return this.httpClient.get<Reservation>(`${this.baseURL}/${id}`);
  }

  /**
   * Créer une nouvelle réservation.
   * @param input données d'entrée (livreId, adherentId)
   */
  createReservation(input: ReservationInput): Observable<Reservation> {
    return this.httpClient.post<Reservation>(`${this.baseURL}`, input);
  }

  /**
   * Annuler une réservation.
   * @param id identifiant de la réservation à annuler
   */
  annulerReservation(id: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${id}/annuler`, {});
  }

  /**
   * Supprimer définitivement une réservation (Admin only).
   * @param id identifiant de la réservation à supprimer
   */
  deleteReservation(id: number): Observable<any> {
    return this.httpClient.delete(`${this.baseURL}/${id}`);
  }

  /**
   * Récupérer la liste des livres (pour le formulaire).
   */
  getBooks(): Observable<Books[]> {
    return this.httpClient.get<Books[]>(`${this.booksURL}`);
  }

  /**
   * Récupérer la liste des utilisateurs (pour le formulaire).
   */
  getUsers(): Observable<Users[]> {
    return this.httpClient.get<Users[]>(`${this.usersURL}`);
  }
}
