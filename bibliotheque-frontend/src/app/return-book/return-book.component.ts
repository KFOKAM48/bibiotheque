import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { fadeAnimation } from '../_animations/route.animation';

@Component({
  selector: 'app-return-book',
  templateUrl: './return-book.component.html',
  styleUrls: ['./return-book.component.css'],
  animations: [fadeAnimation]
})
export class ReturnBookComponent implements OnInit {

  books: Books[] = [];
  borrow: Borrow[] = [];
  pagedBorrows: Borrow[] = [];
  loading: boolean = true;
  returnLoading: number | null = null;

  // Pagination
  currentPage = 1;
  pageSize = 5;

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
    this.booksService.getBooksList().subscribe({
      next: (data) => { this.books = data; },
      error: () => {}
    });
  }

  private getBooksByUser() {
    this.loading = true;
    this.borrowService.getBooksBorrowedByUser(this.userId).subscribe({
      next: (data) => {
        this.borrow = data;
        this.loading = false;
        this.updatePagedBorrows();
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  updatePagedBorrows() {
    const start = (this.currentPage - 1) * this.pageSize;
    this.pagedBorrows = this.borrow.slice(start, start + this.pageSize);
  }

  onPageChange(page: number) {
    this.currentPage = page;
    this.updatePagedBorrows();
  }

  onPageSizeChange(size: number) {
    this.pageSize = size;
    this.currentPage = 1;
    this.updatePagedBorrows();
  }

  brw: Borrow = new Borrow();
  public returnBook(borrowId: number) {
    this.brw.borrowId = borrowId;
    this.returnLoading = borrowId;
    this.borrowService.returnBook(this.brw).subscribe({
      next: () => {
        this.returnLoading = null;
        this.getBooksByUser();
      },
      error: () => {
        this.returnLoading = null;
      }
    });
  }

}
