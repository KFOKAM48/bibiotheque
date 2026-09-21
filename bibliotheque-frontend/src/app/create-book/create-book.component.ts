import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-create-book',
  templateUrl: './create-book.component.html',
  styleUrls: ['./create-book.component.css']
})
export class CreateBookComponent implements OnInit {

  book: Books = new Books();
  errorMessage: string | null = null;

  constructor(private booksService: BooksService,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
  }

  saveBook() {
    this.errorMessage = null;
    this.booksService.createBook(this.book).subscribe({
      next: () => {
        this.goToBooksList();
      },
      error: (err) => {
        this.errorMessage = this.errorMessages.fromHttp(err, this.translate.t('errors.createBook'));
      }
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

  onSubmit() {
    this.saveBook();
  }

}
