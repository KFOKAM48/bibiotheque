import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';

@Component({
  standalone: false,
  selector: 'app-update-book',
  templateUrl: './update-book.component.html',
  styleUrls: ['./update-book.component.css']
})
export class UpdateBookComponent implements OnInit {

  bookId: number;
  book: Books = new Books();
  loading = true;

  constructor(private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.bookId = Number(this.route.snapshot.paramMap.get('bookId'));

    this.booksService.getBookById(this.bookId).subscribe({
      next: (data) => {
        this.book = data;
        this.loading = false;
      },
      error: () => {
        // Le toast d'erreur est géré par l'intercepteur : retour à la liste.
        this.router.navigate(['/books']);
      }
    });
  }

  onSubmit() {
    if (this.loading) {
      return;
    }
    this.booksService.updateBook(this.bookId, this.book).subscribe({
      next: () => { this.goToBooksList(); }
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

}
