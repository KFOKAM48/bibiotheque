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

  books: Books[];
  deleteError: string | null = null;

  constructor(private booksService: BooksService,
    private router: Router) { }

  ngOnInit(): void {
    this.getBooks();
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    });
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  deleteBook(bookId: number) {
    if (confirm('Êtes-vous sûr de vouloir supprimer ce livre ?')) {
      this.deleteError = null;
      this.booksService.deleteBook(bookId).subscribe({
        next: (data) => {
          this.deleteError = null;
          this.getBooks();
        },
        error: (err) => {
          this.deleteError = err.error?.message || 'Erreur lors de la suppression du livre.';
        }
      });
    }
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

}
