import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-registration',
  templateUrl: './registration.component.html',
  styleUrls: ['./registration.component.css']
})
export class RegistrationComponent implements OnInit {

  user: Users = new Users();
  loading = false;
  errorMessage = '';

  constructor(private usersService: UsersService,
    private router: Router) { }

  ngOnInit(): void {
  }

  saveUser() {
    this.loading = true;
    this.errorMessage = '';

    this.usersService.createUser(this.user).subscribe(data => {
      this.goToUsersList();
    },
    error => {
      this.loading = false;
      this.errorMessage = messageErreur(error, "L'adhérent n'a pas pu être inscrit. Réessayez.");
    });
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

  onSubmit() {
    this.saveUser();
  }

}
