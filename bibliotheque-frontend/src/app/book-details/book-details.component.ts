import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';

@Component({
  standalone: false,
  selector: 'app-book-details',
  templateUrl: './book-details.component.html',
  styleUrls: ['./book-details.component.css']
})
export class BookDetailsComponent implements OnInit {

  id: number;
  book: Books = new Books();
  borrow: Borrow[] = [];

  constructor(private route: ActivatedRoute,
    private bookService: BooksService,
    private borrowService: BorrowService
  ) { }

  ngOnInit(): void {
    this.id = Number(this.route.snapshot.paramMap.get('bookId'));

    this.bookService.getBookById(this.id).subscribe({
      next: (data) => { this.book = data; },
      error: () => { /* Le toast d'erreur est géré par l'intercepteur. */ }
    });

    this.getBorrowHistory(this.id);
  }

  private getBorrowHistory(bookId: number) {
    this.borrowService.getBookBorrowHistory(bookId).subscribe({
      next: (data) => { this.borrow = data; },
      error: () => { this.borrow = []; }
    });
  }
}
