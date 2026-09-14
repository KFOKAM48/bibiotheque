import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-users-list',
  templateUrl: './users-list.component.html',
  styleUrls: ['./users-list.component.css']
})
export class UsersListComponent implements OnInit {

  users: Users[] = [];
  loadError = false;

  constructor(private usersService: UsersService,
    private router: Router) { }

  ngOnInit(): void {
    this.getUsers();
    // this.users = [{
    //   "userId": 1,
    //   "name": "tarun",
    //   "username": "tarungowda",
    //   "role": "STUDENT",
    //   "password": "sdklfjlakdsf"
    // }]
  }

  private getUsers() {
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.users = (data || []).map(user => ({
          ...user,
          // Le backend envoie normalement un tableau, mais cette protection évite
          // qu'un adhérent sans rôle casse tout l'écran.
          role: Array.isArray(user.role) ? user.role : (user.role ? [user.role] : [])
        }));
        this.loadError = false;
      },
      error: () => {
        this.users = [];
        this.loadError = true;
      }
    });
  }

  roleNames(user: Users): string {
    return (user.role || [])
      .map((role: { roleName?: string }) => role && role.roleName)
      .filter(Boolean)
      .join(', ');
  }

  isMember(user: Users): boolean {
    return (user.role || []).some((role: { roleName?: string }) => role && role.roleName === 'User');
  }

  userDetails(userId: number) {
    this.router.navigate(['user-details', userId ]);
  }

  updateUser(userId: number) {
    this.router.navigate(['update-user', userId ]);
  }

}
