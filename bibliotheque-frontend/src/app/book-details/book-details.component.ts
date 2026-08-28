import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';

@Component({
  selector: 'app-book-details',
  templateUrl: './book-details.component.html',
  styleUrls: ['./book-details.component.css']
})
export class BookDetailsComponent implements OnInit {

  id: number;
  book: Books = new Books();
  borrow: Borrow[] = [];
  loading = false;
  errorMsg = '';

  constructor(
    private route: ActivatedRoute,
    private bookService: BooksService,
    private borrowService: BorrowService
  ) { }

  ngOnInit(): void {
    this.id = this.route.snapshot.params['bookId'];
    this.loadData();
  }

  loadData() {
    this.loading = true;
    this.errorMsg = '';

    this.bookService.getBookById(this.id).subscribe({
      next: (data) => {
        this.book = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMsg = err.message || 'Livre introuvable.';
        this.loading = false;
      }
    });

    this.borrowService.getBookBorrowHistory(this.id).subscribe({
      next: (data) => this.borrow = data,
      error: () => {}
    });
  }

  reload() {
    this.loadData();
  }
}
