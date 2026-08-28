import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { Observable } from 'rxjs';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { HttpErrorService } from '../_service/http-error.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

  books: Books[];
  borrow: Borrow[];
  message = '';
  erreur = '';

  constructor(
    private borrowService: BorrowService,
    private booksService: BooksService,
    private userAuthService: UserAuthService,
    private httpErrorService: HttpErrorService
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooks();
    this.getBooksByUser();
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data =>{
      this.books = data;
    });
  }

  
  private getBooksByUser() {
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe(data => {
      this.borrow = data;
    })
  }

  brw: Borrow = new Borrow();
  public returnBook(borrowId: number) {
    this.brw.borrowId = borrowId;
    this.message = '';
    this.erreur = '';

    this.borrowService.returnBook(this.brw).subscribe(data => {
      this.message = 'Le retour du livre a bien été enregistré.';
      // Les listes se mettent à jour sans rechargement de la page.
      this.getBooks();
      this.getBooksByUser();
    },
    (error: HttpErrorResponse) => {
      this.erreur = this.httpErrorService.getErrorMessage(error, "L'emprunt demandé n'existe pas.");
    });
  }

}
