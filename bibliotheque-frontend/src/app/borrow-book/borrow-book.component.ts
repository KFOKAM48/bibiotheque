import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css']
})
export class BorrowBookComponent implements OnInit {

  books: Books[];
  loadError: string | null = null;
  borrowError: string | null = null;

  constructor(
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private borrowService: BorrowService,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService
  ) { }

  userId = this.userAuthService.getUserId();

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

  borrow: Borrow = new Borrow();

  borrowBook(bookId: number) {
    this.borrowError = null;
    this.borrow.bookId = bookId;
    this.borrow.userId = this.userId;
    this.borrowService.borrowBook(this.borrow).subscribe({
      next: () => {
        // Rafraîchit la liste pour refléter les exemplaires restants
        this.getBooks();
      },
      error: (err) => {
        this.borrowError = this.errorMessages.fromHttp(err, this.translate.t('errors.borrowBook'));
      }
    });
  }
}
