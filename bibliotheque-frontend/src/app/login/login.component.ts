import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  constructor(
    private userService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router
  ) { }

  ngOnInit() {
  }

  login(loginForm: NgForm) {
    this.userService.login(loginForm.value).subscribe(
      (response: any) => {
        console.log('Réponse du backend:', response);

        // Stocker les rôles
        this.userAuthService.setRoles(response.user.role);

        // Stocker le token (clé "jwtToken")
        this.userAuthService.setToken(response.jwtToken);

        // Stocker l'ID utilisateur
        this.userAuthService.setUserId(response.user.userId);

        // Stocker le nom
        this.userAuthService.setName(response.user.name);

        // Rediriger selon le rôle
        const role = response.user.role[0]?.roleName;
        console.log('Rôle:', role);

        if (role === 'BIBLIOTHECAIRE' || role === 'ROLE_BIBLIOTHECAIRE' || role === 'Admin') {
          this.router.navigate(['/books']);
        } else if (role === 'ADHERENT' || role === 'ROLE_ADHERENT' || role === 'User') {
          this.router.navigate(['/borrow-book']);
        } else {
          this.router.navigate(['/home']);
        }
      },
      (error) => {
        console.error('Erreur connexion:', error);
        alert('Identifiants incorrects');
      }
    );
  }
}
