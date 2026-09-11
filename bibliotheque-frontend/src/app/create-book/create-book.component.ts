import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-create-book',
  templateUrl: './create-book.component.html',
  styleUrls: ['./create-book.component.css']
})
export class CreateBookComponent implements OnInit {

  book: Books = new Books();
  loading = false;
  errorMessage = '';

  constructor(private booksService: BooksService,
    private router: Router) { }

  ngOnInit(): void {
  }

  saveBook() {
    // Champ laissé vide : on référence le livre avec un stock nul plutôt qu'inconnu.
    if (this.book.noOfCopies === null || this.book.noOfCopies === undefined) {
      this.book.noOfCopies = 0;
    }

    this.loading = true;
    this.errorMessage = '';

    this.booksService.createBook(this.book).subscribe(data => {
      this.goToBooksList();
    },
    error => {
      this.loading = false;
      this.errorMessage = messageErreur(error, "Le livre n'a pas pu être ajouté. Réessayez.");
    });
  }

  goToBooksList() {
    this.router.navigate(['/books']);
  }

  onSubmit() {
    this.saveBook();
  }

}
