import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-update-book',
  templateUrl: './update-book.component.html',
  styleUrls: ['./update-book.component.css']
})
export class UpdateBookComponent implements OnInit {

  bookId: number;
  book: Books = new Books();
  loading = false;
  errorMessage = '';

  constructor(private booksService: BooksService,
    private route: ActivatedRoute,
    private router: Router) { }

  ngOnInit(): void {
    this.bookId = this.route.snapshot.params['bookId'];
    this.booksService.getBookById(this.bookId).subscribe(data => {
      this.book = data;
    },
    error => {
      this.errorMessage = messageErreur(error, 'Ce livre est introuvable.');
    })
  }

  onSubmit() {
    // Champ laissé vide : on référence le livre avec un stock nul plutôt qu'inconnu.
    if (this.book.noOfCopies === null || this.book.noOfCopies === undefined) {
      this.book.noOfCopies = 0;
    }

    this.loading = true;
    this.errorMessage = '';

    this.booksService.updateBook(this.bookId, this.book).subscribe( data =>{
        this.goToBooksList();
    },
    error => {
      this.loading = false;
      this.errorMessage = messageErreur(error, "Les modifications n'ont pas pu être enregistrées.");
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

}
