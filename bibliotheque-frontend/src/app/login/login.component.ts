import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { messageErreur } from '../_service/api-error';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Écran de connexion.
 *
 * <p>Trois manques y sont corrigés. L'échec d'authentification partait dans un
 * `console.log` : un mot de passe faux ne produisait rien à l'écran, et
 * l'utilisateur ne pouvait que réessayer à l'aveugle. Rien n'indiquait qu'une
 * requête était en cours, ce qui invitait au double clic. Et aucun champ
 * n'était vérifié avant l'envoi : un formulaire vide partait au serveur pour
 * revenir en 400.
 */
@Component({
  standalone: false,
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  identifiants = { username: '', password: '' };

  envoiEnCours = false;
  erreur: string | null = null;
  /**
   * Passe à vrai à la première soumission. Les erreurs de champ n'apparaissent
   * qu'ensuite, ou après que l'utilisateur a quitté le champ : signaler
   * « obligatoire » sur un formulaire encore vierge est une réprimande avant la
   * faute.
   */
  soumis = false;

  constructor(
    private userService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router
  ) { }

  login(formulaire: NgForm): void {
    this.soumis = true;
    this.erreur = null;

    if (formulaire.invalid || this.envoiEnCours) {
      return;
    }

    this.envoiEnCours = true;

    this.userService.login(this.identifiants).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: (reponse: any) => {
        this.envoiEnCours = false;
        this.userAuthService.setRoles(reponse.user.role);
        this.userAuthService.setToken(reponse.jwtToken);
        this.userAuthService.setUserId(reponse.user.userId);
        this.userAuthService.setName(reponse.user.name);

        // Le tableau de bord s'adapte au rôle : les deux profils y atterrissent.
        this.router.navigate(['/']);
      },
      error: (err: HttpErrorResponse) => {
        this.envoiEnCours = false;
        this.erreur = messageErreur(err);
      }
    });
  }
}
