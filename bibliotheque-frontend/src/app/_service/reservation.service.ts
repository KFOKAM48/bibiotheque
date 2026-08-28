import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Reservation, ReservationRequest, ReservationStatut } from '../_model/reservation';

/**
 * Seul point d'entree HTTP du module Reservation : aucun composant n'appelle
 * HttpClient directement.
 *
 * <p>Comme BooksService et UsersService, ce service ne gere pas les erreurs. Il
 * expose des Observable bruts et laisse au conteneur le soin de decider ce qui
 * s'affiche : c'est lui, et lui seul, qui connait la difference entre une
 * erreur de chargement (qui remplace la liste) et une erreur de creation (qui
 * s'affiche a cote du formulaire).
 */
@Injectable({
  providedIn: 'root'
})
export class ReservationService {

  // En developpement apiUrl vaut 'http://localhost:8080'.
  // En production il vaut '/api', d'ou une URL en /api/api/reservations : ce
  // n'est pas une faute de frappe. nginx retire le premier segment
  // (proxy_pass http://backend:8080/) et le backend recoit /api/reservations.
  private baseURL = `${environment.apiUrl}/api/reservations`;

  constructor(private httpClient: HttpClient) { }

  /**
   * Liste les reservations, filtrees par statut si l'appelant en fournit un.
   *
   * <p>Le filtrage est fait par le serveur (RequestParam `statut`) plutot qu'en
   * memoire : c'est la requete que le controleur expose deja, et elle reste
   * juste quand la table grandit.
   */
  lister(statut?: ReservationStatut): Observable<Reservation[]> {
    let params = new HttpParams();
    if (statut) {
      params = params.set('statut', statut);
    }
    return this.httpClient.get<Reservation[]>(this.baseURL, { params });
  }

  creer(requete: ReservationRequest): Observable<Reservation> {
    return this.httpClient.post<Reservation>(this.baseURL, requete);
  }

  /**
   * RG-05 : passe la reservation en ANNULEE.
   *
   * <p>Le corps vide est obligatoire — la signature de HttpClient.patch exige un
   * corps, et le controleur ne lit rien d'autre que l'identifiant de l'URL.
   */
  annuler(reservationId: number): Observable<Reservation> {
    return this.httpClient.patch<Reservation>(`${this.baseURL}/${reservationId}/annuler`, {});
  }
}
