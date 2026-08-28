import { Component, OnInit } from '@angular/core';
import { Borrow } from '../_model/borrow';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css']
})
export class ReturnBookComponent implements OnInit {

  borrow: Borrow[] = [];
  loading = false;
  errorMsg = '';
  userId = this.userAuthService.getUserId();

  constructor(
    private borrowService: BorrowService,
    private userAuthService: UserAuthService
  ) { }

  ngOnInit(): void {
    this.loadData();
  }

  loadData() {
    this.loading = true;
    this.errorMsg = '';
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe({
      next: (data) => {
        this.borrow = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMsg = err.message || 'Impossible de charger vos emprunts.';
        this.loading = false;
      }
    });
  }

  returnBook(borrowId: number) {
    const brw: Borrow = new Borrow();
    brw.borrowId = borrowId;
    this.borrowService.returnBook(brw).subscribe({
      next: () => this.loadData(),
      error: (err) => alert(err.message || 'Erreur lors du retour.')
    });
  }
}
