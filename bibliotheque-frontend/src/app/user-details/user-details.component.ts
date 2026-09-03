import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { UsersService } from '../_service/users.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-user-details',
  templateUrl: './user-details.component.html',
  styleUrls: ['./user-details.component.css']
})
export class UserDetailsComponent implements OnInit {

  id: number;
  book: Books;
  borrow: Borrow[];
  user: Users;
  loadError: string | null = null;

  constructor(private route: ActivatedRoute,
    private bookService: BooksService,
    private borrowService: BorrowService,
    private errorMessages: ErrorMessageService,
    public userService: UsersService,
    public translate: TranslationService
  ) { }

  ngOnInit(): void {
    this.id = this.route.snapshot.params['userId'];
    this.loadDetails();
  }

  loadDetails(): void {
    this.loadError = null;
    this.user = new Users();
    this.userService.getUserById(this.id).subscribe({
      next: (data) => {
        this.user = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadUser'));
      }
    });

    this.borrowService.getBooksBorrowedByUser(this.id).subscribe({
      next: (data) => {
        this.borrow = data;
      },
      error: (err) => {
        this.loadError = this.errorMessages.fromHttp(err, this.translate.t('errors.loadHistory'));
      }
    });
  }

}
