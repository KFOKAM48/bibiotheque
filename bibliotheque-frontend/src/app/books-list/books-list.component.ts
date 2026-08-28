import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';

@Component({
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[] = [];
  loading = false;
  errorMsg = '';

  constructor(
    private booksService: BooksService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.loadBooks();
  }

  loadBooks() {
    this.loading = true;
    this.errorMsg = '';
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.books = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMsg = err.message || 'Impossible de charger les livres.';
        this.loading = false;
      }
    });
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId]);
  }

  deleteBook(bookId: number) {
    if (confirm('Supprimer ce livre ?')) {
      this.booksService.deleteBook(bookId).subscribe({
        next: () => this.loadBooks(),
        error: (err) => alert(err.message || 'Erreur lors de la suppression.')
      });
    }
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId]);
  }
}
