import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent implements OnInit {

  errorMessage: string | null = null;

  constructor(private userService: UsersService,
    private userAuthSerivce: UserAuthService,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService
  ) { }

  ngOnInit() {
  }

  login(loginForm: NgForm) {
    this.userService.login(loginForm.value).subscribe(
      (response: any)=>{
        this.userAuthSerivce.setRoles(response.user.role);
        this.userAuthSerivce.setToken(response.jwtToken);
        this.userAuthSerivce.setUserId(response.user.userId);
        this.userAuthSerivce.setName(response.user.name);

        // Un compte sans rôle ferait planter role[0] et gèlerait la page de
        // login : on accède au rôle de façon défensive.
        // La casse des rôles peut varier entre la base et le frontend
        // (ex. "ADHERENT" en base vs "Adherent" attendu), on compare en minuscules.
        const roles = response.user.role;
        const role = roles && roles[0] ? roles[0].roleName : null;
        const roleLower = role ? role.toLowerCase() : '';
        if (roleLower === 'admin') {
          this.router.navigate(['/books']);
        } else if (roleLower === 'user' || roleLower === 'adherent') {
          this.router.navigate(['/borrow-book']);
        } else if (roleLower === 'bibliothecaire') {
          this.router.navigate(['/reservations']);
        } else {
          console.error('Compte sans rôle valide :', response.user, role);
        }
      },
      (error: any)=>{
        this.errorMessage = this.toLoginMessage(error);
      }
    );
  }

  /**
   * Transforme une erreur de connexion en message lisible :
   * serveur injoignable, mauvais identifiants, compte désactivé…
   */
  private toLoginMessage(error: any): string {
    const raw =
      (error && error.error && typeof error.error === 'object' && error.error.message) ||
      (error && typeof error.error === 'string' ? error.error : null);

    if (raw === 'INVALID_CREDENTIALS') {
      return this.translate.t('errors.loginBadCredentials');
    }
    if (raw === 'USER_DISABLED') {
      return this.translate.t('errors.loginDisabled');
    }
    return this.errorMessages.fromHttp(error, this.translate.t('errors.login'));
  }

}