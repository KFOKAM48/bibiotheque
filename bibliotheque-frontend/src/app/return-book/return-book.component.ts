import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

  books: Books[] = [];
  borrow: Borrow[] = [];
  message: string = '';

  constructor(
    private borrowService: BorrowService,
    private booksService: BooksService,
    private userAuthService: UserAuthService
  ) { }

  userId = this.userAuthService.getUserId();

  ngOnInit(): void {
    this.getBooksByUser();
  }

  private getBooksByUser() {
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe(data => {
      this.borrow = data.filter(b => b.returnDate === null);
    });
  }

  public returnBook(borrowId: number) {
    const brw: Borrow = new Borrow();
    brw.borrowId = borrowId;
    this.borrowService.returnBook(brw).subscribe(data => {
      this.message = 'Livre retourné avec succès !';
      this.getBooksByUser();
      setTimeout(() => this.message = '', 3000);
    },
    error => {
      console.log(error);
      this.message = 'Erreur lors du retour.';
    });
  }
}
