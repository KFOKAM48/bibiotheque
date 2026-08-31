import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Role } from '../_model/role';
import { Users } from '../_model/users';
import { UserAuthService } from './user-auth.service';

@Injectable({
  providedIn: 'root'
})
export class UsersService {

  private baseURL = `${environment.apiUrl}/admin/users`;
  requestHeader = new HttpHeaders(
    { 'No-Auth': 'True' }
  );

  constructor(
    private httpClient: HttpClient,
    private userAuthService: UserAuthService
  ) { }

  /**
   * Echange un couple identifiant / mot de passe contre un jeton.
   *
   * <p>L'en-tete `No-Auth` dit a l'intercepteur de ne pas joindre de jeton :
   * c'est justement la requete qu'on emet quand on n'en a pas encore.
   *
   * <p>Le parametre etait type `NgForm` alors que la methode recoit la *valeur*
   * du formulaire, pas le formulaire lui-meme. Le type decrit desormais ce qui
   * transite reellement.
   */
  public login(identifiants: { username: string; password: string }) {
    return this.httpClient.post(`${environment.apiUrl}/authenticate`, identifiants, {
      headers: this.requestHeader,
    });
  }

  public roleMatch(allowedRoles: any): boolean {
    const userRoles: any = this.userAuthService.getRoles();

    if (userRoles != null && userRoles) {
      for (let i = 0; i < userRoles.length; i++) {
        for (let j = 0; j < allowedRoles.length; j++) {
          if (userRoles[i].roleName === allowedRoles[j]) {
            return true;
          }
        }
      }
    }

    return false;
  }

  getUsersList(): Observable<Users[]> {
    return this.httpClient.get<Users[]>(`${this.baseURL}`);
  }

  /**
   * Roles existants (GET /admin/roles).
   *
   * <p>Alimente les listes deroulantes de role. Le formulaire faisait
   * auparavant saisir le nom du role a la main dans un champ texte libre : la
   * moindre faute de frappe etait refusee par le serveur, qui n'accepte que les
   * roles deja en base.
   */
  getRoles(): Observable<Role[]> {
    return this.httpClient.get<Role[]>(`${environment.apiUrl}/admin/roles`);
  }

  deleteUser(userId: number): Observable<Object> {
    return this.httpClient.delete(`${this.baseURL}/${userId}`);
  }

  createUser(user: Users): Observable<Object> {
    return this.httpClient.post(`${this.baseURL}`, user);
  }

  getUserById(userId: number): Observable<Users> {
    return this.httpClient.get<Users>(`${this.baseURL}/${userId}`);
  }

  updateUser(userId: number, user: Users): Observable<Object> {
    return this.httpClient.put(`${this.baseURL}/${userId}`, user);
  }

}
