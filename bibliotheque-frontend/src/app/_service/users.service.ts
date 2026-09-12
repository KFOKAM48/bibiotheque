import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { LoginResponse } from '../_model/login-response';
import { Users } from '../_model/users';
import { UserAuthService } from './user-auth.service';

@Injectable({
  providedIn: 'root'
})
export class UsersService {

  private baseURL = `${environment.apiUrl}admin/users`;

  constructor(
    private httpClient: HttpClient,
    private userAuthService: UserAuthService
  ) { }

  /**
   * Connexion. La requête porte l'en-tête `No-Auth` : elle ne passe pas par
   * l'intercepteur JWT et le composant gère lui-même succès et erreurs.
   */
  public login(loginData: NgForm): Observable<LoginResponse> {
    const headers = new HttpHeaders({ 'No-Auth': 'True' });
    return this.httpClient.post<LoginResponse>(`${environment.apiUrl}authenticate`, loginData, { headers });
  }

  /**
   * Vérifie que l'utilisateur connecté possède au moins un des rôles autorisés.
   */
  public roleMatch(allowedRoles: string[]): boolean {
    const userRoles = this.userAuthService.getRoles();
    if (!userRoles || userRoles.length === 0) {
      return false;
    }
    const roleNames: string[] = userRoles.map((role: any) => role.roleName);
    return roleNames.some(roleName => allowedRoles.includes(roleName));
  }

  getUsersList(): Observable<Users[]> {
    return this.httpClient.get<Users[]>(`${this.baseURL}`);
  }

  createUser(user: Users): Observable<Users> {
    return this.httpClient.post<Users>(`${this.baseURL}`, user);
  }

  getUserById(userId: number): Observable<Users> {
    return this.httpClient.get<Users>(`${this.baseURL}/${userId}`);
  }

  updateUser(userId: number, user: Users): Observable<Users> {
    return this.httpClient.put<Users>(`${this.baseURL}/${userId}`, user);
  }
}
