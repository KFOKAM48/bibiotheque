import { Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root'
})
export class UserAuthService {

  constructor() { }

  public setRoles(roles: any[]): void {
    localStorage.setItem('roles', JSON.stringify(roles));
  }

  public getRoles(): any[] {
    const raw = localStorage.getItem('roles');
    return raw ? JSON.parse(raw) : [];
  }

  public setToken(jwtToken: string): void {
    localStorage.setItem('jwtToken', jwtToken);
  }

  public getToken(): string | null {
    return localStorage.getItem('jwtToken');
  }

  public setUserId(userId: number): void {
    localStorage.setItem('userId', JSON.stringify(userId));
  }

  public getUserId(): number {
    const raw = localStorage.getItem('userId');
    return raw ? Number(JSON.parse(raw)) : 0;
  }

  public setName(name: string): void {
    localStorage.setItem('name', JSON.stringify(name));
  }

  public getName(): string | null {
    const raw = localStorage.getItem('name');
    return raw ? JSON.parse(raw) : null;
  }

  public clear(): void {
    localStorage.clear();
  }

  public isLoggedIn(): boolean {
    return !!this.getToken() && this.getRoles().length > 0;
  }
}
