import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

  books: Books[];
  borrow: Borrow[];
  loadError = '';
  actionError = '';
  successMessage = '';
  retourEnCours: number | null = null;

  constructor(
    private borrowService: BorrowService,
    private booksService: BooksService,
    private userAuthService: UserAuthService
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
    this.getBooksByUser();
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    },
    error => {
      // Le catalogue n'est qu'un complément ici : l'écran reste utilisable sans lui.
    });
  }

  private getBooksByUser() {
    this.loadError = '';
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe(data => {
      this.borrow = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger vos emprunts.');
    })
  }

  brw: Borrow = new Borrow();
  public returnBook(borrowId: number) {
    this.actionError = '';
    this.successMessage = '';
    this.retourEnCours = borrowId;

    this.brw.borrowId = borrowId;
    this.borrowService.returnBook(this.brw).subscribe(data => {
      this.retourEnCours = null;
      this.successMessage = 'Retour enregistré. Merci !';
      this.getBooksByUser();
    },
    error => {
      this.retourEnCours = null;
      this.actionError = messageErreur(error, "Le retour n'a pas pu être enregistré.");
    });
  }

}
