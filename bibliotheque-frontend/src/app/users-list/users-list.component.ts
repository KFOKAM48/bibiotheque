// src/app/users-list/users-list.component.ts

import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { UsersService } from '../_service/users.service';
import { Users } from '../_model/users';

@Component({
  selector: 'app-users-list',
  templateUrl: './users-list.component.html',
  styleUrls: ['./users-list.component.css']
})
export class UsersListComponent implements OnInit {

  users: Users[] = [];

  constructor(
    private usersService: UsersService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.getUsers();
  }

  getUsers(): void {
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.users = data;
        console.log('Utilisateurs reçus:', this.users);
      },
      error: (err) => {
        console.error('Erreur chargement utilisateurs:', err);
        alert('❌ Erreur\n\nImpossible de charger la liste des utilisateurs.');
      }
    });
  }

  // ⭐ MÉTHODE POUR RÉCUPÉRER LE NOM DU RÔLE EN TOUTE SÉCURITÉ
  getRoleName(user: any): string {
    if (user.role && Array.isArray(user.role) && user.role.length > 0) {
      const role = user.role[0];
      return role?.roleName || role?.rolename || 'Aucun rôle';
    }
    return 'Aucun rôle';
  }

  viewHistory(userId: number): void {
    this.router.navigate(['/user-details', userId]);
  }

  editUser(userId: number): void {
    this.router.navigate(['/update-user', userId]);
  }
}
