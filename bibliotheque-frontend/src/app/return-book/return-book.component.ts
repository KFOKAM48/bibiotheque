import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Borrow } from '../_model/borrow';
import { messageErreur } from '../_service/api-error';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Emprunts de l'adhérent connecté, et retour des livres.
 *
 * <p>L'écran chargeait le catalogue complet sans jamais l'utiliser, n'affichait
 * ni chargement ni erreur, et ne rafraîchissait pas la liste après un retour :
 * le livre rendu restait affiché comme sorti. Le titre du livre était par
 * ailleurs remplacé par son identifiant numérique — le backend renvoie
 * désormais `bookName`, il n'y a plus lieu de faire deviner.
 */
@Component({
  standalone: false,
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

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


  emprunts: Borrow[] = [];

  chargement = false;
  erreurChargement: string | null = null;
  erreurAction: string | null = null;

  /** Emprunt dont le retour est en cours, s'il y en a un. */
  retourEnCours: number | null = null;
  /** Emprunt visé par la confirmation. */
  empruntARendre: Borrow | null = null;

  userId!: number;

  constructor(
    private borrowService: BorrowService,
    private userAuthService: UserAuthService,
    private toasts: ToastService,
  ) { }

  ngOnInit(): void {
    this.userId = this.userAuthService.getUserId();
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreurChargement = null;

    this.borrowService.getBooksBorrowedByUser(this.userId).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: data => {
        this.emprunts = data;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.emprunts = [];
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  /** Emprunts encore ouverts, les seuls sur lesquels agir. */
  get enCours(): Borrow[] {
    return this.emprunts.filter(emprunt => !emprunt.returnDate);
  }

  /** Historique : ce qui a déjà été rendu. */
  get rendus(): Borrow[] {
    return this.emprunts.filter(emprunt => !!emprunt.returnDate);
  }

  demanderRetour(emprunt: Borrow): void {
    this.empruntARendre = emprunt;
    this.erreurAction = null;
  }

  fermerConfirmation(): void {
    if (this.retourEnCours === null) {
      this.empruntARendre = null;
    }
  }

  get messageConfirmation(): string {
    const emprunt = this.empruntARendre;
    if (!emprunt) { return ''; }
    return `« ${emprunt.bookName ?? 'Ce livre'} » sera marqué comme rendu et remis en rayon. `
      + `Si un adhérent l'attend, il lui sera proposé aussitôt.`;
  }

  confirmerRetour(): void {
    const emprunt = this.empruntARendre;
    if (!emprunt) { return; }

    this.retourEnCours = emprunt.borrowId;
    this.erreurAction = null;

    const demande = new Borrow();
    demande.borrowId = emprunt.borrowId;

    this.borrowService.returnBook(demande).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.retourEnCours = null;
        this.empruntARendre = null;
        this.toasts.succes('Livre rendu', `« ${emprunt.bookName ?? 'Le livre'} » est de retour en rayon.`);
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.retourEnCours = null;
        this.empruntARendre = null;
        this.erreurAction = messageErreur(err);
        // L'emprunt a pu être clos entre-temps : on resynchronise pour afficher
        // l'état réel plutôt que celui d'avant le refus.
        this.charger();
      }
    });
  }

  suivreParId(_index: number, emprunt: Borrow): number {
    return emprunt.borrowId;
  }
}
