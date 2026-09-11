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


  // Le rôle est stocké dans un tableau côté API ; on expose ici la seule valeur
  // que le formulaire manipule, sans jamais déréférencer un tableau vide.
  get roleName(): string {
    return this.user.role && this.user.role.length ? this.user.role[0].roleName : '';
  }

  set roleName(valeur: string) {
    if (!this.user.role || !this.user.role.length) {
      this.user.role = [{ roleName: valeur }];
    } else {
      this.user.role[0].roleName = valeur;
    }
  }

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
