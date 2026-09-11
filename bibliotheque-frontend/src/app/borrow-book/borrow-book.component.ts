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
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css']
})
export class BorrowBookComponent implements OnInit {

  books: Books[];
  adherents: Users[] = [];
  loadError = '';
  actionError = '';
  successMessage = '';
  empruntEnCours: number | null = null;

  constructor(
    private booksService: BooksService,
    private usersService: UsersService,
    private userAuthService: UserAuthService,
    private borrowService: BorrowService,
  ) { }

  userId = this.userAuthService.getUserId();

  // L'agent d'accueil (Admin) enregistre l'emprunt au nom d'un adhérent ;
  // un adhérent connecté n'emprunte que pour lui-même.
  estAdmin = this.usersService.roleMatch(['Admin']);
  adherentId: number | null = this.usersService.roleMatch(['Admin']) ? null : this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
    if (this.estAdmin) {
      this.getAdherents();
    }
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

  private getAdherents() {
    this.usersService.getUsersList().subscribe(data => {
      this.adherents = data;
    },
    error => {
      this.loadError = messageErreur(error, 'Impossible de charger la liste des adhérents.');
    });
  }

  borrow: Borrow = new Borrow();

  borrowBook(bookId: number) {
    this.actionError = '';
    this.successMessage = '';

    if (this.adherentId === null || this.adherentId === undefined) {
      this.actionError = "Sélectionnez d'abord l'adhérent au nom duquel enregistrer l'emprunt.";
      return;
    }

    this.empruntEnCours = bookId;

    this.borrow.bookId = bookId;
    this.borrow.userId = this.adherentId;

    this.borrowService.borrowBook(this.borrow).subscribe(reponse => {
      this.empruntEnCours = null;
      // Le contrôleur répond 200 même quand le livre est en rupture : le refus se lit
      // dans le texte de la réponse, pas dans le statut HTTP.
      if (reponse && reponse.indexOf('out of stock') !== -1) {
        this.actionError = "Ce livre n'a plus d'exemplaire disponible.";
      } else {
        this.successMessage = 'Emprunt enregistré. Le livre est à rendre sous sept jours.';
      }
      this.getBooks();
    },
    error => {
      this.empruntEnCours = null;
      this.actionError = messageErreur(error, "L'emprunt n'a pas pu être enregistré.");
    });
  }
}
