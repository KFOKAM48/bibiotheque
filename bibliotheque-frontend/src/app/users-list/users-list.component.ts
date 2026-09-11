import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { libelleRole } from '../_model/role';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { UsersService } from '../_service/users.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Liste des comptes.
 *
 * <p>L'écran ne montrait ni chargement ni erreur : un backend arrêté laissait
 * un tableau vide, indiscernable d'une base sans utilisateur. La recherche et
 * le filtre par rôle travaillent en mémoire — `GET /admin/users` n'expose aucun
 * paramètre, et en ajouter un toucherait au contrat de l'API.
 */
@Component({
  standalone: false,
  selector: 'app-users-list',
  templateUrl: './users-list.component.html',
  styleUrls: ['./users-list.component.css']
})
export class UsersListComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  /**
   * Lignes du squelette de chargement.
   *
   * <p>Champ figé plutôt que tableau littéral dans le gabarit : une nouvelle
   * référence à chaque cycle de détection ferait reconstruire les éléments du
   * `*ngFor`, et l'animation du squelette repartirait de zéro à chaque passage.
   */
  readonly squelettes = [1, 2, 3, 4];


  users: Users[] = [];

  recherche = '';
  filtreRole = 'TOUS';

  chargement = false;
  erreur: string | null = null;

  constructor(
    private usersService: UsersService,
    private router: Router) { }

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = null;

    this.usersService.getUsersList().pipe(rafraichirLaVue(this.cd)).subscribe({
      next: data => {
        this.users = data;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.users = [];
        this.erreur = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  get comptesFiltres(): Users[] {
    const terme = this.recherche.trim().toLowerCase();

    return this.users.filter(compte => {
      if (this.filtreRole !== 'TOUS' && this.roleBrut(compte) !== this.filtreRole) {
        return false;
      }
      if (!terme) { return true; }
      return [compte.name, compte.username]
        .some(champ => (champ ?? '').toLowerCase().includes(terme));
    });
  }

  get filtreActif(): boolean {
    return this.recherche.trim() !== '' || this.filtreRole !== 'TOUS';
  }

  reinitialiserFiltres(): void {
    this.recherche = '';
    this.filtreRole = 'TOUS';
  }

  /** Nom technique du premier rôle : un compte n'en porte qu'un dans ce projet. */
  roleBrut(compte: Users): string {
    return compte.role?.length ? compte.role[0].roleName : '';
  }

  /** Libellé affiché du rôle. */
  role(compte: Users): string {
    return libelleRole(this.roleBrut(compte));
  }

  /** L'historique d'emprunts n'a de sens que pour un adhérent. */
  estAdherent(compte: Users): boolean {
    return this.roleBrut(compte) === 'User';
  }

  /** Initiales de l'avatar. */
  initiales(compte: Users): string {
    const nom = (compte.name || compte.username || '?').trim();
    return nom.split(/\s+/).slice(0, 2).map(mot => mot[0]).join('').toUpperCase();
  }

  ajouter(): void { this.router.navigate(['/register-user']); }
  consulter(userId: number): void { this.router.navigate(['user-details', userId]); }
  modifier(userId: number): void { this.router.navigate(['update-user', userId]); }

  suivreParId(_index: number, compte: Users): number {
    return compte.userId;
  }
}
