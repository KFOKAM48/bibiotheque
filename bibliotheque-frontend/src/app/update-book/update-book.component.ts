import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';

@Component({
  selector: 'app-update-book',
  templateUrl: './update-book.component.html',
  styleUrls: ['./update-book.component.css']
})
export class UpdateBookComponent implements OnInit {

  bookId: number;
  book: Books = new Books();
  errorMsg = '';

  constructor(
    private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.bookId = this.route.snapshot.params['bookId'];
    this.booksService.getBookById(this.bookId).subscribe({
      next: (data) => this.book = data,
      error: (err) => this.errorMsg = err.message || 'Livre introuvable.'
    });
  }

  onSubmit() {
    this.errorMsg = '';
    this.booksService.updateBook(this.bookId, this.book).subscribe({
      next: () => this.goToBooksList(),
      error: (err) => this.errorMsg = err.message || 'Erreur lors de la modification.'
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }
}
