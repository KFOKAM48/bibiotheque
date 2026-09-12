import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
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
  errorMessage: string | null = null;
  submitting: boolean = false;

  constructor(private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.bookId = this.route.snapshot.params['bookId'];
    this.booksService.getBookById(this.bookId).subscribe(data => {
      this.book = data;
    })
  }

  onSubmit() {
    this.submitting = true;
    this.errorMessage = null;
    this.booksService.updateBook(this.bookId, this.book).subscribe(data => {
      this.submitting = false;
      this.goToBooksList();
    },
    error => {
      this.submitting = false;
      this.errorMessage = error.error?.message || 'Erreur lors de la modification du livre.';
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

}
