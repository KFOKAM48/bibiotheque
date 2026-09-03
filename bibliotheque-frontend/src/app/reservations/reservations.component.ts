import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { Reservation } from '../_model/reservation';
import { ReservationRequest } from '../_model/reservation-request';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { ReservationService } from '../_service/reservation.service';
import { TranslationService } from '../_service/translation.service';
import { ErrorMessageService } from '../_service/error-message.service';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit {

  reservations: Reservation[] = [];
  books: Books[] = [];
  users: Users[] = [];

  loading = true;
  listError: string | null = null;
  formError: string | null = null;
  cancelError: string | null = null;

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
    private errorMessages: ErrorMessageService,
    public translate: TranslationService
  ) { }

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.listError = null;
    this.formError = null;
    this.cancelError = null;

    forkJoin({
      reservations: this.reservationService.getReservations(),
      books: this.booksService.getBooksList(),
      users: this.usersService.getUsersList()
    }).subscribe({
      next: (data) => {
        this.reservations = data.reservations;
        this.books = data.books;
        this.users = data.users;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.listError = this.errorMessages.fromHttp(err, "Impossible de charger les réservations.");
      }
    });
  }

  refreshReservations(): void {
    this.formError = null;
    this.reservationService.getReservations().subscribe({
      next: (data) => {
        this.reservations = data;
      },
      error: (err) => {
        this.listError = this.errorMessages.fromHttp(err, "Erreur lors du rafraîchissement de la liste.");
      }
    });
  }

  onCreateReservation(request: ReservationRequest): void {
    this.formError = null;
    this.cancelError = null;
    this.reservationService.createReservation(request).subscribe({
      next: () => {
        this.refreshReservations();
      },
      error: (err) => {
        this.formError = this.errorMessages.fromHttp(err, "Erreur inattendue lors de la création.");
      }
    });
  }

  onCancelReservation(id: number): void {
    this.cancelError = null;
    this.reservationService.annulerReservation(id).subscribe({
      next: (updated) => {
        const index = this.reservations.findIndex(r => r.reservationId === id);
        if (index !== -1) {
          this.reservations = [
            ...this.reservations.slice(0, index),
            updated,
            ...this.reservations.slice(index + 1)
          ];
        }
      },
      error: (err) => {
        this.cancelError = this.errorMessages.fromHttp(err, "Erreur lors de l'annulation.");
      }
    });
  }
}
