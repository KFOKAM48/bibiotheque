import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { Books } from '../_model/books';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Modification d'un livre.
 *
 * <p>Le formulaire ne s'affiche qu'une fois le livre chargé : l'ouvrir vide
 * puis y injecter les valeurs donne un écran qui saute, et laisse la porte
 * ouverte à une soumission avant l'arrivée des données. Un identifiant inconnu
 * (404) s'affiche comme tel, au lieu du formulaire vide que produisait
 * l'absence de branche d'erreur.
 */
@Component({
  standalone: false,
  selector: 'app-update-book',
  templateUrl: './update-book.component.html',
  styleUrls: ['./update-book.component.css']
})
export class UpdateBookComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  bookId!: number;
  book: Books = new Books();

  chargement = false;
  erreurChargement: string | null = null;

  envoiEnCours = false;
  erreur: string | null = null;

  constructor(
    private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router,
    private toasts: ToastService) { }

  ngOnInit(): void {
    this.bookId = Number(this.route.snapshot.params['bookId']);
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreurChargement = null;

    this.booksService.getBookById(this.bookId).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: livre => {
        this.book = livre;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  enregistrer(livre: Books): void {
    this.envoiEnCours = true;
    this.erreur = null;

    this.booksService.updateBook(this.bookId, livre).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.envoiEnCours = false;
        this.toasts.succes('Livre modifié', `« ${livre.bookName} » a été mis à jour.`);
        this.router.navigate(['/books']);
      },
      error: (err: HttpErrorResponse) => {
        this.envoiEnCours = false;
        this.erreur = messageErreur(err);
      }
    });
  }

  retour(): void {
    this.router.navigate(['/books']);
  }
}
