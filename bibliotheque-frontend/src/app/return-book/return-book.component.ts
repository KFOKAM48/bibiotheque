import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';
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
  adherents: Users[] = [];
  loadError = '';
  actionError = '';
  successMessage = '';
  retourEnCours: number | null = null;

  constructor(
    private borrowService: BorrowService,
    private booksService: BooksService,
    private usersService: UsersService,
    private userAuthService: UserAuthService
  ) { }

  userId = this.userAuthService.getUserId();

  // Même principe que l'emprunt : l'Admin consulte et solde les emprunts d'un adhérent.
  estAdmin = this.usersService.roleMatch(['Admin']);
  adherentId: number | null = this.usersService.roleMatch(['Admin']) ? null : this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
    if (this.estAdmin) {
      this.getAdherents();
    } else {
      this.getBooksByUser();
    }
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    },
    error => {
      // Le catalogue n'est qu'un complément ici : l'écran reste utilisable sans lui.
    });
  }

  private getAdherents() {
    this.usersService.getUsersList().subscribe(data => {
      this.adherents = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger la liste des adhérents.');
    });
  }

  public adherentChange() {
    this.borrow = undefined!;
    this.successMessage = '';
    this.actionError = '';
    this.getBooksByUser();
  }

  private getBooksByUser() {
    if (this.adherentId === null || this.adherentId === undefined) {
      return;
    }

    this.loadError = '';
    this.borrowService.getBooksBorrowedByUser(this.adherentId).subscribe(data => {
      this.borrow = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger les emprunts.');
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
