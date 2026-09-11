import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Observable } from 'rxjs';
import { Users } from '../_model/users';
import { UserAuthService } from './user-auth.service';
import { environment } from '../../environments/environment';  //  IMPORTER ENVIRONMENT

@Injectable({
  providedIn: 'root'
})
export class UsersService {

  //  URL depuis l'environnement
  private baseURL = `${environment.apiUrl}/admin/users`;

  requestHeader = new HttpHeaders(
    { 'No-Auth': 'True' }
  );

  constructor(
    private httpClient: HttpClient,
    private userAuthService: UserAuthService
  ) { }

  //  LOGIN AVEC URL DEPUIS L'ENVIRONNEMENT
  public login(loginData: NgForm) {
    return this.httpClient.post(`${environment.apiUrl}/authenticate`, loginData, {
      headers: this.requestHeader,
    });
  }

  public roleMatch(allowedRoles: any): boolean {
    const userRoles: any = this.userAuthService.getRoles();

    if (userRoles != null && userRoles && userRoles.length > 0) {
      for (let i = 0; i < userRoles.length; i++) {
        for (let j = 0; j < allowedRoles.length; j++) {
          const roleName = userRoles[i].roleName;
          const roleNameWithPrefix = 'ROLE_' + roleName;

          // ⭐ Accepter avec ou sans préfixe ROLE_
          if (roleName === allowedRoles[j] || roleNameWithPrefix === allowedRoles[j]) {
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
