import { Component, OnInit } from '@angular/core';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UserAuthService } from '../_service/user-auth.service';
import { fadeAnimation } from '../_animations/route.animation';

@Component({
  selector: 'app-borrow-book',
  templateUrl: './borrow-book.component.html',
  styleUrls: ['./borrow-book.component.css'],
  animations: [fadeAnimation]
})
export class BorrowBookComponent implements OnInit {

  books: Books[] = [];
  pagedBooks: Books[] = [];
  loading: boolean = true;
  borrowLoading: number | null = null;

  // Pagination
  currentPage = 1;
  pageSize = 5;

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
    this.loading = true;
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.books = data;
        this.loading = false;
        this.updatePagedBooks();
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  updatePagedBooks() {
    const start = (this.currentPage - 1) * this.pageSize;
    this.pagedBooks = this.books.slice(start, start + this.pageSize);
  }

  onPageChange(page: number) {
    this.currentPage = page;
    this.updatePagedBooks();
  }

  onPageSizeChange(size: number) {
    this.pageSize = size;
    this.currentPage = 1;
    this.updatePagedBooks();
  }

  borrow: Borrow = new Borrow();

  borrowBook(bookId: number) {
    this.borrow.bookId = bookId;
    this.borrow.userId = this.userId;
    this.borrowLoading = bookId;
    this.borrowService.borrowBook(this.borrow).subscribe({
      next: () => {
        this.borrowLoading = null;
        this.getBooks();
      },
      error: () => {
        this.borrowLoading = null;
      }
    });
  }
}
