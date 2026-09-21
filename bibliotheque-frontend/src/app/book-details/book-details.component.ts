import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-book-details',
  templateUrl: './book-details.component.html',
  styleUrls: ['./book-details.component.css']
})
export class BookDetailsComponent implements OnInit {

  id: number;
  book: Books;
  borrow: Borrow[];
  user: Users;
  loadError: string | null = null;

  constructor(private route: ActivatedRoute,
    private bookService: BooksService,
    private borrowService: BorrowService,
    private errorMessages: ErrorMessageService,
    public userService: UsersService,
    public translate: TranslationService
  ) { }

  ngOnInit(): void {
    this.id = this.route.snapshot.params['bookId'];
    this.loadDetails();
  }

  loadDetails(): void {
    this.loadError = null;
    this.book = new Books();
    this.bookService.getBookById(this.id).subscribe({
      next: (data) => {
        this.book = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadBook'));
      }
    });

    this.borrowService.getBookBorrowHistory(this.id).subscribe({
      next: (data) => {
        this.borrow = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadHistory'));
      }
    });
  }

  public getUserData(userId: number): string {
    this.user = new Users();
    this.userService.getUserById(userId).subscribe(data => {
      this.user = data;
    });
    return this.user.name;
  }
}
