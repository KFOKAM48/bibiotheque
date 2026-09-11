import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Ajout d'un livre.
 *
 * <p>L'échec partait auparavant dans un `console.log` : un refus du serveur ne
 * produisait rien à l'écran, le formulaire restait en place et l'utilisateur
 * cliquait à nouveau sans savoir ce qui n'allait pas. Le message métier est
 * désormais rendu au formulaire, et le succès confirmé par une notification.
 */
@Component({
  standalone: false,
  selector: 'app-create-book',
  templateUrl: './create-book.component.html',
  styleUrls: ['./create-book.component.css']
})
export class CreateBookComponent {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  book: Books = new Books();
  envoiEnCours = false;
  erreur: string | null = null;

  constructor(
    private booksService: BooksService,
    private router: Router,
    private toasts: ToastService) { }

  enregistrer(livre: Books): void {
    this.envoiEnCours = true;
    this.erreur = null;

    this.booksService.createBook(livre).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.envoiEnCours = false;
        this.toasts.succes('Livre ajouté', `« ${livre.bookName} » figure désormais au catalogue.`);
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
