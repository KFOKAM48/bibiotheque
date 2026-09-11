import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Emprunt d'un livre par un adhérent.
 *
 * <p>L'écran ne rendait aucun compte : succès comme échec partaient dans un
 * `console.log`, la liste n'était jamais rafraîchie, et le stock affiché
 * restait faux jusqu'au rechargement de la page. Or les refus sont fréquents et
 * légitimes — plus aucun exemplaire, ou exemplaire mis de côté pour un
 * réservataire (RG-07) — et le message du serveur les explique.
 */
@Component({
  standalone: false,
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css']
})
export class BorrowBookComponent implements OnInit {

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
  readonly squelettes = [1, 2, 3, 4, 5, 6];


  books: Books[] = [];
  recherche = '';

  chargement = false;
  erreurChargement: string | null = null;
  erreurAction: string | null = null;

  /** Livre dont l'emprunt est en cours, s'il y en a un. */
  empruntEnCours: number | null = null;

  userId!: number;

  constructor(
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private borrowService: BorrowService,
    private toasts: ToastService,
  ) { }

  ngOnInit(): void {
    this.userId = this.userAuthService.getUserId();
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreurChargement = null;

    this.booksService.getBooksList().pipe(rafraichirLaVue(this.cd)).subscribe({
      next: data => {
        this.books = data;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.books = [];
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  get livresFiltres(): Books[] {
    const terme = this.recherche.trim().toLowerCase();
    if (!terme) { return this.books; }

    return this.books.filter(livre =>
      [livre.bookName, livre.bookAuthor, livre.bookGenre]
        .some(champ => (champ ?? '').toLowerCase().includes(terme)));
  }

  exemplaires(livre: Books): number {
    return livre.noOfCopies ?? 0;
  }

  emprunter(livre: Books): void {
    this.empruntEnCours = livre.bookId;
    this.erreurAction = null;

    const demande = new Borrow();
    demande.bookId = livre.bookId;
    demande.userId = this.userId;

    this.borrowService.borrowBook(demande).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.empruntEnCours = null;
        this.toasts.succes('Livre emprunté',
          `« ${livre.bookName} » est à vous. À rendre sous sept jours.`);
        // Le stock a changé : la liste est relue plutôt que corrigée à la main,
        // pour rester d'accord avec le serveur.
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.empruntEnCours = null;
        this.erreurAction = messageErreur(err);
        this.charger();
      }
    });
  }

  suivreParId(_index: number, livre: Books): number {
    return livre.bookId;
  }
}
