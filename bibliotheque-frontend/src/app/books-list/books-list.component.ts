import { ApplicationRef, ChangeDetectorRef, Component, NgZone, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books'
import { BooksService } from '../_service/books.service';

@Component({
  standalone: false,
  selector: 'app-books-list',
  templateUrl: './books-list.component.html',
  styleUrls: ['./books-list.component.css']
})
export class BooksListComponent implements OnInit {

  books: Books[];

  constructor(private booksService: BooksService,
    private router: Router,
    private cdr: ChangeDetectorRef,
    private appRef: ApplicationRef,
    private zone: NgZone) { }

  ngOnInit(): void {
    console.log('DIAG ngOnInit appele');
    this.getBooks();
  }

  private getBooks() {
    console.log('DIAG getBooks: avant subscribe');
    this.booksService.getBooksList().subscribe({
      next: data => { console.log('DIAG next recu, longueur =', (data as any)?.length, 'type =', Object.prototype.toString.call(data)); this.books = data; console.log('DIAG this.books =', JSON.stringify(this.books)?.slice(0,80));
        console.log('DIAG zone =', this.zone.constructor.name, 'isInAngularZone =', NgZone.isInAngularZone());
        console.log('DIAG lignes avant detectChanges =', document.querySelectorAll('tbody tr').length);
        this.cdr.detectChanges();
        console.log('DIAG lignes apres detectChanges =', document.querySelectorAll('tbody tr').length);
        this.appRef.tick();
        console.log('DIAG lignes apres appRef.tick =', document.querySelectorAll('tbody tr').length); },
      error: err => console.log('DIAG ERREUR', err && err.message, err && err.status),
      complete: () => console.log('DIAG complete')
    });
  }

  updateBook(bookId: number) {
    this.router.navigate(['update-book', bookId ]);
  }

  deleteBook(bookId: number) {
    this.booksService.deleteBook(bookId).subscribe( data=> {
      this.getBooks();
    });
  }

  bookDetails(bookId: number) {
    this.router.navigate(['book-details', bookId ]);
  }

}
