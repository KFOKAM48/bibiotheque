import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';
import { fadeAnimation } from '../_animations/route.animation';

@Component({
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css'],
  animations: [fadeAnimation]
})
export class BooksListComponent implements OnInit {

  books: Books[] = [];
  pagedBooks: Books[] = [];
  deleteError: string | null = null;
  loading: boolean = true;

  // Pagination
  currentPage = 1;
  pageSize = 5;

  // Confirm modal
  showDeleteModal = false;
  bookToDeleteId: number | null = null;

  constructor(private booksService: BooksService,
    private router: Router) { }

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

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  openDeleteModal(bookId: number) {
    this.bookToDeleteId = bookId;
    this.showDeleteModal = true;
  }

  confirmDelete() {
    if (this.bookToDeleteId === null) return;
    this.deleteError = null;
    this.booksService.deleteBook(this.bookToDeleteId).subscribe({
      next: () => {
        this.showDeleteModal = false;
        this.bookToDeleteId = null;
        this.getBooks();
      },
      error: (err) => {
        this.showDeleteModal = false;
        this.bookToDeleteId = null;
        this.deleteError = err.error?.message || 'Erreur lors de la suppression du livre.';
      }
    });
  }

  cancelDelete() {
    this.showDeleteModal = false;
    this.bookToDeleteId = null;
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

  getDeleteBookName(): string {
    if (this.bookToDeleteId === null) return '';
    const book = this.books.find(b => b.bookId === this.bookToDeleteId);
    return book ? book.bookName : '';
  }
}
