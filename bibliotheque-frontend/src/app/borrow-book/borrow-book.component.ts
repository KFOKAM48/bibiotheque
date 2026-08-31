import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css']
})
export class BorrowBookComponent implements OnInit {

  books: Books[];
  loadError = '';
  actionError = '';
  successMessage = '';
  empruntEnCours: number | null = null;

  constructor(
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private borrowService: BorrowService,
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
  }

  private getBooks() {
    this.loadError = '';
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger les livres disponibles.');
    });
  }

  borrow: Borrow = new Borrow();

  borrowBook(bookId: number) {
    this.actionError = '';
    this.successMessage = '';
    this.empruntEnCours = bookId;

    this.borrow.bookId = bookId;
    this.borrow.userId = this.userId;

    this.borrowService.borrowBook(this.borrow).subscribe(data => {
      this.empruntEnCours = null;
      this.successMessage = 'Emprunt enregistré. Le livre est à rendre sous sept jours.';
      this.getBooks();
    },
    error => {
      this.empruntEnCours = null;
      this.actionError = messageErreur(error, "L'emprunt n'a pas pu être enregistré.");
    });
  }
}
