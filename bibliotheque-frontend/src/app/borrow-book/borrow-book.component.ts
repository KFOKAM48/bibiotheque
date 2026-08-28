import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { HttpErrorService } from '../_service/http-error.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css']
})
export class BorrowBookComponent implements OnInit {

  books: Books[];
  message = '';
  erreur = '';

  constructor(
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private borrowService: BorrowService,
    private httpErrorService: HttpErrorService,
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    });
  }

  borrow: Borrow = new Borrow();

  borrowBook(bookId: number) {
    this.borrow.bookId = bookId;
    this.borrow.userId = this.userId;
    this.message = '';
    this.erreur = '';

    this.borrowService.borrowBook(this.borrow).subscribe(data => {
      this.message = data;
      // La liste se met à jour sans rechargement de la page.
      this.getBooks();
    },
    (error: HttpErrorResponse) => {
      this.erreur = this.httpErrorService.getErrorMessage(error, "Le livre demandé n'existe pas.");
    });
  }
}
