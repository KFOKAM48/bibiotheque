import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Historique des emprunts d'un livre.
 *
 * <p>La colonne « emprunteur » n'affichait qu'un identifiant numérique. Une
 * méthode `getUserData()` tentait bien d'aller chercher le nom, mais elle
 * lançait une requête et retournait immédiatement une valeur non encore
 * arrivée — appelée depuis le template, à chaque cycle de détection, elle
 * déclenchait une requête par ligne et par passage. Le backend renvoie
 * désormais `userName` dans la réponse : le nom est là, sans requête
 * supplémentaire.
 */
@Component({
  standalone: false,
  selector: 'app-book-details',
  templateUrl: './book-details.component.html',
  styleUrls: ['./book-details.component.css']
})
export class BookDetailsComponent implements OnInit {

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


  bookId!: number;
  book: Books = new Books();
  emprunts: Borrow[] = [];

  chargement = false;
  erreur: string | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private bookService: BooksService,
    private borrowService: BorrowService,
  ) { }

  ngOnInit(): void {
    this.bookId = Number(this.route.snapshot.params['bookId']);
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = null;

    forkJoin({
      livre: this.bookService.getBookById(this.bookId),
      emprunts: this.borrowService.getBookBorrowHistory(this.bookId),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ livre, emprunts }) => {
        this.book = livre;
        this.emprunts = emprunts;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreur = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  get empruntsEnCours(): number {
    return this.emprunts.filter(e => !e.returnDate).length;
  }

  retour(): void {
    this.router.navigate(['/books']);
  }

  suivreParId(_index: number, emprunt: Borrow): number {
    return emprunt.borrowId;
  }
}
