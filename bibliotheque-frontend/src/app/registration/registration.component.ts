import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-registration',
  templateUrl: './registration.component.html',
  styleUrls: ['./registration.component.css']
})
export class RegistrationComponent implements OnInit {

  user: Users = new Users();
  errorMsg = '';
  successMsg = '';

  constructor(
    private usersService: UsersService,
    private router: Router
  ) {
    this.user.role = [{ roleName: 'User' }];
  }

  ngOnInit(): void { }

  saveUser() {
    this.errorMsg = '';
    this.successMsg = '';
    this.usersService.createUser(this.user).subscribe({
      next: () => {
        this.successMsg = 'Utilisateur créé avec succès.';
        setTimeout(() => this.goToUsersList(), 1500);
      },
      error: (err) => {
        this.errorMsg = err.message || 'Erreur lors de la création.';
      }
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

  onSubmit() {
    this.saveUser();
  }
}
