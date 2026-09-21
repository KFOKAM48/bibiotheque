import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[];
  loadError: string | null = null;
  actionError: string | null = null;

  constructor(private booksService: BooksService,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
    this.getBooks();
  }

  getBooks() {
    this.loadError = null;
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.books = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadBooks'));
      }
    });
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  deleteBook(bookId: number) {
    this.actionError = null;
    this.booksService.deleteBook(bookId).subscribe({
      next: () => {
        this.getBooks();
      },
      error: (err) => {
        this.actionError = this.errorMessages.fromHttp(err, this.translate.t('errors.deleteBook'));
      }
    });
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

}
