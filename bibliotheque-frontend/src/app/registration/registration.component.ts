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
  errorMessage: string | null = null;
  submitting: boolean = false;
  showPassword: boolean = false;

  constructor(private usersService: UsersService,
    private router: Router) {
    this.user.role = [{ roleName: '' }];
  }

  ngOnInit(): void {
  }

  saveUser() {
    this.submitting = true;
    this.errorMessage = null;
    this.usersService.createUser(this.user).subscribe(data => {
      this.submitting = false;
      this.goToUsersList();
    },
    error => {
      this.submitting = false;
      this.errorMessage = error.error?.message || 'Erreur lors de la création de l\'utilisateur.';
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

  onSubmit() {
    this.saveUser();
  }

}
