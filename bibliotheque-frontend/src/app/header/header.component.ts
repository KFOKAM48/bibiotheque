import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent implements OnInit {

  constructor(
    private userAuthService: UserAuthService,
    private router: Router,
    public userService: UsersService
  ) { }

  ngOnInit(): void {
  }

  // Vérifier si l'utilisateur est connecté
  public isUserLoggedIn(): boolean {
    const token = this.userAuthService.getToken();
    return token !== null && token !== undefined && token !== '';
  }

  // Récupérer le nom de l'utilisateur
  public getUsername(): string {
    const name = this.userAuthService.getName();
    return name || 'Utilisateur';
  }

  // Vérifier si l'utilisateur est ADMIN
  public isAdmin(): boolean {
    const roles = this.userAuthService.getRoles();
    if (!roles || roles.length === 0) return false;
    return roles.some((r: any) => r.roleName === 'ADMIN' || r.roleName === 'Admin');
  }

  // Vérifier si l'utilisateur est BIBLIOTHECAIRE
  public isBibliothecaire(): boolean {
    const roles = this.userAuthService.getRoles();
    if (!roles || roles.length === 0) return false;
    return roles.some((r: any) => r.roleName === 'BIBLIOTHECAIRE');
  }

  // Vérifier si l'utilisateur est ADHERENT ou USER
  public isUser(): boolean {
    const roles = this.userAuthService.getRoles();
    if (!roles || roles.length === 0) return false;
    return roles.some((r: any) =>
      r.roleName === 'ADHERENT' ||
      r.roleName === 'USER' ||
      r.roleName === 'User'
    );
  }

  // Alias pour la compatibilité avec l'ancien code
  public isLoggedIn(): boolean {
    return this.isUserLoggedIn();
  }

  // Déconnexion
  public logout(): void {
    this.userAuthService.clear();
    this.router.navigate(['/login']);
  }
}
