import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';

@Component({
  selector: 'app-create-book',
  templateUrl: './create-book.component.html',
  styleUrls: ['./create-book.component.css']
})
export class CreateBookComponent implements OnInit {

  book: Books = new Books();
  errorMessage: string | null = null;
  submitting: boolean = false;

  constructor(private booksService: BooksService,
    private router: Router) { }

  ngOnInit(): void {
  }

  saveBook() {
    this.submitting = true;
    this.errorMessage = null;
    this.booksService.createBook(this.book).subscribe(data => {
      this.submitting = false;
      this.goToBooksList();
    },
    error => {
      this.submitting = false;
      this.errorMessage = error.error?.message || 'Erreur lors de la création du livre.';
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

  onSubmit() {
    this.saveBook();
  }

}
