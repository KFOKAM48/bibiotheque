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
  constructor(private usersService: UsersService,
    private router: Router) { }

  ngOnInit(): void {
    // user.role n'est pas initialisé dans le modèle : sans cette ligne, la
    // liaison role[0].roleName échoue et un compte peut être créé SANS rôle,
    // ce qui bloque ensuite la connexion (cf. login.component.ts).
    this.user.role = [{ roleName: 'User' }];
  }

  saveUser() {
    this.usersService.createUser(this.user).subscribe(data => {
      console.log(data);
      this.goToUsersList();
    },
    error => console.log(error));
  }

  goToUsersList() {
    this.router.navigate(['/users']);
  }

  onSubmit() {
    console.log(this.user);
    this.saveUser();
  }

}
