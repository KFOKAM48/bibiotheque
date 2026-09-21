import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Observable } from 'rxjs';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-update-book',
  templateUrl: './update-book.component.html',
  styleUrls: ['./update-book.component.css']
})
export class UpdateBookComponent implements OnInit {

  bookId: number;
  book: Books = new Books();
  loadError: string | null = null;
  saveError: string | null = null;

  constructor(private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService) { }

  ngOnInit(): void {
    this.bookId = this.route.snapshot.params['bookId'];
    this.getBook();
  }

  getBook() {
    this.loadError = null;
    this.booksService.getBookById(this.bookId).subscribe({
      next: (data) => {
        this.book = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadBook'));
      }
    });
  }

  onSubmit() {
    this.saveError = null;
    this.booksService.updateBook(this.bookId, this.book).subscribe({
      next: () => {
        this.goToBooksList();
      },
      error: (err) => {
        this.saveError = this.errorMessages.fromHttp(err, this.translate.t('errors.updateBook'));
      }
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

}
