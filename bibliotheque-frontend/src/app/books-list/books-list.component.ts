import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';
import { messageErreur } from '../_service/api-error';

@Component({
  standalone: false,
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[] = [];

  chargement = false;
  erreurChargement: string | null = null;
  /** Refus de suppression : le serveur explique ce qui bloque, on l'affiche. */
  erreurAction: string | null = null;
  suppressionEnCours: number | null = null;

  constructor(private booksService: BooksService,
    private router: Router,
    private cdr: ChangeDetectorRef) { }

  ngOnInit(): void {
    this.getBooks();
  }

  private getBooks() {
    this.chargement = true;
    this.erreurChargement = null;

    this.booksService.getBooksList().subscribe({
      next: data => {
        this.books = data;
        this.chargement = false;
        this.cdr.markForCheck();
      },
      error: (err: HttpErrorResponse) => {
        this.books = [];
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  reessayer() {
    this.getBooks();
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  /**
   * Supprime un livre du catalogue.
   *
   * <p>La suppression n'aboutit pas toujours : le serveur repond 409 lorsque le
   * livre porte encore des reservations ou des emprunts en cours, et le corps de
   * la reponse nomme ce qui bloque. Ce refus n'etait relie a rien — l'abonnement
   * n'avait pas de branche d'erreur — de sorte que le bouton paraissait
   * simplement ne rien faire.
   */
  deleteBook(bookId: number) {
    const livre = this.books.find(b => b.bookId === bookId);
    const titre = livre?.bookName ?? `#${bookId}`;
    if (!window.confirm(`Supprimer définitivement le livre « ${titre} » ?`)) {
      return;
    }

    this.suppressionEnCours = bookId;
    this.erreurAction = null;

    this.booksService.deleteBook(bookId).subscribe({
      next: () => {
        this.suppressionEnCours = null;
        this.getBooks();
      },
      error: (err: HttpErrorResponse) => {
        this.suppressionEnCours = null;
        this.erreurAction = messageErreur(err);
      }
    });
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

}
