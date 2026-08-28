import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { ReservationRequest } from '../_model/reservation';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  @Output() submitForm = new EventEmitter<ReservationRequest>();

  books: any[] = [];
  users: any[] = [];
  selectedBookId: number | null = null;
  selectedAdherentId: number | null = null;

  constructor(
    private booksService: BooksService,
    private usersService: UsersService
  ) { }

  ngOnInit(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => this.books = data,
      error: () => {}
    });
    this.usersService.getUsersList().subscribe({
      next: (data) => this.users = data,
      error: () => {}
    });
  }

  get isFormValid(): boolean {
    return this.selectedBookId !== null && this.selectedAdherentId !== null;
  }

  onSubmit(): void {
    if (!this.isFormValid) return;
    const request: ReservationRequest = {
      livreId: this.selectedBookId!,
      adherentId: this.selectedAdherentId!
    };
    this.submitForm.emit(request);
    this.selectedBookId = null;
    this.selectedAdherentId = null;
  }
}
