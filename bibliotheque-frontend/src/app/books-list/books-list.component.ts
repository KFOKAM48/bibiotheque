import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { ToastService } from '../_shared/toast/toast.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/** Valeurs du filtre de disponibilité. */
export type FiltreDispo = 'TOUS' | 'DISPONIBLE' | 'INDISPONIBLE';

/**
 * Catalogue : liste, recherche, filtre, suppression.
 *
 * <p>La recherche et le filtre travaillent en mémoire, sur la liste déjà
 * chargée : le backend n'expose aucun paramètre de recherche sur
 * `GET /admin/books`, et en inventer un supposerait de toucher au contrat de
 * l'API, ce que la consigne interdit. Sur un catalogue de bibliothèque, le
 * filtrage local est instantané et n'ajoute aucune requête.
 */
@Component({
  standalone: false,
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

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
  readonly squelettes = [1, 2, 3, 4, 5];


  books: Books[] = [];

  recherche = '';
  filtreDispo: FiltreDispo = 'TOUS';

  chargement = false;
  erreurChargement: string | null = null;
  /** Refus de suppression : le serveur explique ce qui bloque, on l'affiche. */
  erreurAction: string | null = null;

  /** Livre visé par la modale de confirmation, s'il y en a un. */
  livreASupprimer: Books | null = null;
  suppressionEnCours = false;

  constructor(
    private booksService: BooksService,
    private router: Router,
    private toasts: ToastService) { }

  ngOnInit(): void {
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

  /**
   * Liste effectivement affichée.
   *
   * <p>La recherche porte sur le titre, l'auteur et le genre : c'est ce qu'on a
   * en tête quand on cherche un livre, et se limiter au titre obligerait à en
   * connaître l'orthographe exacte.
   */
  get livresFiltres(): Books[] {
    const terme = this.recherche.trim().toLowerCase();

    return this.books.filter(livre => {
      const exemplaires = livre.noOfCopies ?? 0;

      if (this.filtreDispo === 'DISPONIBLE' && exemplaires <= 0) { return false; }
      if (this.filtreDispo === 'INDISPONIBLE' && exemplaires > 0) { return false; }

      if (!terme) { return true; }
      return [livre.bookName, livre.bookAuthor, livre.bookGenre]
        .some(champ => (champ ?? '').toLowerCase().includes(terme));
    });
  }

  get filtreActif(): boolean {
    return this.recherche.trim() !== '' || this.filtreDispo !== 'TOUS';
  }

  reinitialiserFiltres(): void {
    this.recherche = '';
    this.filtreDispo = 'TOUS';
  }

  ajouter(): void { this.router.navigate(['/create-book']); }
  modifier(bookId: number): void { this.router.navigate(['update-book', bookId]); }
  consulter(bookId: number): void { this.router.navigate(['book-details', bookId]); }

  demanderSuppression(livre: Books): void {
    this.livreASupprimer = livre;
    this.erreurAction = null;
  }

  annulerSuppression(): void {
    if (!this.suppressionEnCours) {
      this.livreASupprimer = null;
    }
  }

  /**
   * Supprime le livre confirmé dans la modale.
   *
   * <p>La suppression n'aboutit pas toujours : le serveur répond 409 lorsque le
   * livre porte une réservation active ou un emprunt en cours, et le corps de la
   * réponse nomme ce qui bloque. Ce refus est affiché en bandeau, au-dessus de
   * la liste qui reste consultable.
   */
  confirmerSuppression(): void {
    const livre = this.livreASupprimer;
    if (!livre) { return; }

    this.suppressionEnCours = true;
    this.erreurAction = null;

    this.booksService.deleteBook(livre.bookId).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.suppressionEnCours = false;
        this.livreASupprimer = null;
        this.toasts.succes('Livre supprimé', `« ${livre.bookName} » a été retiré du catalogue.`);
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.suppressionEnCours = false;
        this.livreASupprimer = null;
        this.erreurAction = messageErreur(err);
      }
    });
  }

  /** Évite de reconstruire toutes les lignes à chaque rafraîchissement. */
  suivreParId(_index: number, livre: Books): number {
    return livre.bookId;
  }
}
