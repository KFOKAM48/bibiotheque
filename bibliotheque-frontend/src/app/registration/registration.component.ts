import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Role } from '../_model/role';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { UsersService } from '../_service/users.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Création d'un compte.
 *
 * <p>Les rôles sont chargés au montage : la liste déroulante du formulaire ne
 * propose que des valeurs que le serveur accepte, là où l'ancien champ de texte
 * libre laissait passer n'importe quoi pour se faire refuser en 400.
 */
@Component({
  standalone: false,
  selector: 'app-registration',
  templateUrl: './registration.component.html',
  styleUrls: ['./registration.component.css']
})
export class RegistrationComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  user: Users = new Users();
  roles: Role[] = [];

  rolesEnChargement = false;
  envoiEnCours = false;
  erreur: string | null = null;

  constructor(
    private usersService: UsersService,
    private router: Router,
    private toasts: ToastService) { }

  ngOnInit(): void {
    this.chargerLesRoles();
  }

  private chargerLesRoles(): void {
    this.rolesEnChargement = true;

    this.usersService.getRoles().pipe(rafraichirLaVue(this.cd)).subscribe({
      next: roles => {
        this.roles = roles;
        this.rolesEnChargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.roles = [];
        this.rolesEnChargement = false;
        // Signalé sur le formulaire : sans rôle sélectionnable, la création ne
        // peut pas aboutir, autant le dire tout de suite.
        this.erreur = `La liste des rôles n'a pas pu être chargée : ${messageErreur(err)}`;
      }
    });
  }

  enregistrer(compte: Users): void {
    this.envoiEnCours = true;
    this.erreur = null;

    this.usersService.createUser(compte).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.envoiEnCours = false;
        this.toasts.succes('Compte créé', `${compte.name} peut désormais se connecter.`);
        this.router.navigate(['/users']);
      },
      error: (err: HttpErrorResponse) => {
        this.envoiEnCours = false;
        this.erreur = messageErreur(err);
      }
    });
  }

  retour(): void {
    this.router.navigate(['/users']);
  }
}
