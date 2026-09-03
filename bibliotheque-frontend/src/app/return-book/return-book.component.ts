import { Component, OnInit } from '@angular/core';
import { Observable } from 'rxjs';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

  books: Books[];
  borrow: Borrow[];
  loadError: string | null = null;
  returnError: string | null = null;

  constructor(
    private borrowService: BorrowService,
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll() {
    this.loadError = null;
    this.getBooks();
    this.getBooksByUser();
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.books = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadBooks'));
      }
    });
  }

  private getBooksByUser() {
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe({
      next: (data) => {
        this.borrow = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadHistory'));
      }
    });
  }

  brw: Borrow = new Borrow();
  public returnBook(borrowId: number) {
    this.returnError = null;
    this.brw.borrowId = borrowId;
    this.borrowService.returnBook(this.brw).subscribe({
      next: () => {
        // Rafraîchit la liste pour retirer le livre retourné
        this.loadAll();
      },
      error: (err) => {
        this.returnError = this.errorMessages.fromHttp(err, this.translate.t('errors.returnBook'));
      }
    });
  }

}
