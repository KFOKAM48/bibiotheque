import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[];
  loadError = '';
  actionError = '';
  suppressionEnCours: number | null = null;

  constructor(private booksService: BooksService,
    private router: Router) { }

  ngOnInit(): void {
    this.getBooks();
  }

  private getBooks() {
    this.loadError = '';
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger le catalogue.');
    });
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  deleteBook(bookId: number) {
    this.actionError = '';
    this.suppressionEnCours = bookId;

    this.booksService.deleteBook(bookId).subscribe( data=> {
      this.suppressionEnCours = null;
      this.getBooks();
    },
    error => {
      this.suppressionEnCours = null;
      this.actionError = messageErreur(error, "Ce livre n'a pas pu être supprimé.");
    });
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

}
