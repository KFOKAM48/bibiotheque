import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';

@Component({
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[] = [];

  constructor(
    private booksService: BooksService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.getBooks();
  }

  // Récupérer la liste des livres
  private getBooks(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.books = data;
      },
      error: (err) => {
        console.error('Erreur chargement livres:', err);
        alert('❌ Erreur\n\nImpossible de charger la liste des livres.');
      }
    });
  }

  // Mettre à jour un livre
  updateBook(bookId: number): void {
    this.router.navigate(['update-book', bookId]);
  }

  // ⭐ SUPPRIMER UN LIVRE AVEC GESTION D'ERREUR
  deleteBook(bookId: number): void {
    // Demander confirmation
    const confirmation = confirm(`⚠️ Confirmation\n\nVoulez-vous vraiment supprimer ce livre (ID: ${bookId}) ?`);

    if (!confirmation) {
      return;
    }

    this.booksService.deleteBook(bookId).subscribe({
      next: () => {
        alert('✅ Succès\n\nLivre supprimé avec succès !');
        this.getBooks(); // Rafraîchir la liste
      },
      error: (err) => {
        console.error('Erreur suppression livre:', err);

        // ⭐ GESTION DES ERREURS AVEC POP-UP
        let message = '';

        if (err.status === 500) {
          message = 'Erreur serveur.\n\n';
          // Vérifier si c'est une erreur de contrainte (livre référencé)
          if (err.error?.message && err.error.message.includes('ConstraintViolationException')) {
            message += '❌ Ce livre ne peut pas être supprimé car il est référencé dans des emprunts ou réservations.\n\n';
            message += '💡 Solution : Supprimez d\'abord les emprunts ou réservations associés à ce livre.';
          } else if (err.error?.message && err.error.message.includes('DataIntegrityViolationException')) {
            message += '❌ Ce livre est utilisé ailleurs dans la base de données.\n\n';
            message += '💡 Solution : Supprimez d\'abord les dépendances.';
          } else {
            message += 'Veuillez réessayer plus tard.';
          }
        } else if (err.status === 403) {
          message = 'Accès interdit.\n\nVous n\'avez pas les droits pour supprimer ce livre.';
        } else if (err.status === 404) {
          message = 'Livre non trouvé.\n\nCe livre n\'existe pas ou a déjà été supprimé.';
        } else if (err.status === 401) {
          message = 'Session expirée.\n\nVeuillez vous reconnecter.';
        } else {
          message = 'Erreur lors de la suppression.\n\nVeuillez réessayer.';
        }

        alert(`❌ Erreur\n\n${message}`);
      }
    });
  }

  // Voir les détails d'un livre
  bookDetails(bookId: number): void {
    this.router.navigate(['book-details', bookId]);
  }
}
