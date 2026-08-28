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
    private router: Router) {
    // Initialiser role pour éviter l'erreur au premier rendu
    this.user.role = [{ roleId: null, roleName: '' }];
  }

  ngOnInit(): void {
  }

  saveUser() {
    // Transformer le champ role texte en tableau d'objets Role pour le backend
    const roleText = this.user.role[0]?.roleName || '';
    const userToSend: any = {
      name: this.user.name,
      username: this.user.username,
      password: this.user.password,
      role: [{ roleId: null, roleName: roleText }]
    };
    this.usersService.createUser(userToSend).subscribe(data => {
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
