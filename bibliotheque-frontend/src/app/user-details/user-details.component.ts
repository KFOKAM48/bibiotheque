import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Borrow } from '../_model/borrow';
import { libelleRole } from '../_model/role';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Historique des emprunts d'un adhérent.
 *
 * <p>Le titre du livre remplace l'identifiant numérique qu'affichait l'ancienne
 * colonne : le backend renvoie `bookName` avec chaque emprunt.
 */
@Component({
  standalone: false,
  selector: 'app-user-details',
  templateUrl: './user-details.component.html',
  styleUrls: ['./user-details.component.css']
})
export class UserDetailsComponent implements OnInit {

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
  readonly squelettes = [1, 2, 3];


  userId!: number;
  user: Users = new Users();
  emprunts: Borrow[] = [];

  chargement = false;
  erreur: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private userService: UsersService,
    private borrowService: BorrowService,
  ) { }

  ngOnInit(): void {
    this.userId = Number(this.route.snapshot.params['userId']);
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = null;

    forkJoin({
      compte: this.userService.getUserById(this.userId),
      emprunts: this.borrowService.getBooksBorrowedByUser(this.userId),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ compte, emprunts }) => {
        this.user = compte;
        this.emprunts = emprunts;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreur = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  get role(): string {
    return libelleRole(this.user.role?.length ? this.user.role[0].roleName : null);
  }

  get enCours(): number {
    return this.emprunts.filter(e => !e.returnDate).length;
  }

  get enRetard(): number {
    return this.emprunts.filter(e => e.enRetard).length;
  }

  retour(): void {
    this.router.navigate(['/users']);
  }

  suivreParId(_index: number, emprunt: Borrow): number {
    return emprunt.borrowId;
  }
}
