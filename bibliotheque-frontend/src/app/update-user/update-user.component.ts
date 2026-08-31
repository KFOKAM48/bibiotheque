import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Role } from '../_model/role';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { UsersService } from '../_service/users.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Modification d'un compte.
 *
 * <p>Le compte et la liste des rôles sont chargés ensemble : le formulaire n'a
 * de sens qu'une fois les deux disponibles, puisque le rôle courant doit être
 * présélectionné parmi les valeurs proposées.
 *
 * <p>Le mot de passe n'est pas modifiable ici — le backend lui réserve sa
 * propre route, et l'écran ne prétend donc pas le faire.
 */
@Component({
  standalone: false,
  selector: 'app-update-user',
  templateUrl: './update-user.component.html',
  styleUrls: ['./update-user.component.css']
})
export class UpdateUserComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  userId!: number;
  user: Users = new Users();
  roles: Role[] = [];

  chargement = false;
  erreurChargement: string | null = null;

  envoiEnCours = false;
  erreur: string | null = null;

  constructor(
    private usersService: UsersService,
    private route: ActivatedRoute,
    private router: Router,
    private toasts: ToastService) { }

  ngOnInit(): void {
    this.userId = Number(this.route.snapshot.params['userId']);
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreurChargement = null;

    forkJoin({
      compte: this.usersService.getUserById(this.userId),
      roles: this.usersService.getRoles(),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ compte, roles }) => {
        this.user = compte;
        this.roles = roles;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  enregistrer(compte: Users): void {
    this.envoiEnCours = true;
    this.erreur = null;

    this.usersService.updateUser(this.userId, compte).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.envoiEnCours = false;
        this.toasts.succes('Compte modifié', `Les informations de ${compte.name} ont été mises à jour.`);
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
