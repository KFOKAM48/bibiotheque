import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  errorMsg = '';

  constructor(
    private userService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router,
    private route: ActivatedRoute
  ) { }

  ngOnInit() {
    this.route.queryParams.subscribe(params => {
      if (params['error'] === 'serveur') {
        this.errorMsg = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
      } else if (params['error'] === 'session') {
        this.errorMsg = 'Votre session a expiré. Veuillez vous reconnecter.';
      }
    });
  }

  login(loginForm: NgForm) {
    this.errorMsg = '';
    this.userService.login(loginForm.value).subscribe(
      (response: any) => {
        this.userAuthService.setRoles(response.user.role);
        this.userAuthService.setToken(response.jwtToken);
        this.userAuthService.setUserId(response.user.userId);
        this.userAuthService.setName(response.user.name);

        const role = response.user.role[0].roleName;
        if (role === 'Admin') {
          this.router.navigate(['/books']);
        } else {
          this.router.navigate(['/borrow-book']);
        }
      },
      (error) => {
        if (error.status === 0) {
          this.errorMsg = 'Impossible de contacter le serveur. Le backend est-il démarré ?';
        } else if (error.status === 401 || error.status === 403) {
          this.errorMsg = 'Identifiants incorrects. Vérifiez votre nom d\'utilisateur et mot de passe.';
        } else {
          this.errorMsg = error.message || 'Une erreur est survenue.';
        }
      }
    );
  }
}
