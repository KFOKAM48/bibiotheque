import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin } from 'rxjs';
import { Books } from '../_model/books';
import { Reservation, ReservationCreateRequest, ReservationStatus } from '../_model/reservation';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';
import { LanguageService } from '../_service/language.service';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit {
  reservations: Reservation[] = [];
  books: Books[] = [];
  users: Users[] = [];
  selectedStatus = '';
  loading = false;
  loadError = '';
  formError = '';
  actionError = '';
  successMessage = '';
  submitting = false;
  cancellingId: number | null = null;
  readonly statuses: ReservationStatus[] = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
    private language: LanguageService
  ) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.loadError = '';
    this.successMessage = '';
    const statut = this.selectedStatus as ReservationStatus;
    forkJoin({
      reservations: this.reservationService.getReservations(statut || undefined),
      books: this.booksService.getBooksList(),
      users: this.usersService.getUsersList()
    }).subscribe({
      next: data => {
        this.reservations = data.reservations;
        this.books = data.books;
        this.users = data.users;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.loadError = 'Impossible de joindre le serveur ou de charger les réservations. Vérifiez que le backend est démarré puis réessayez.';
      }
    });
  }

  create(request: ReservationCreateRequest): void {
    this.submitting = true;
    this.formError = '';
    this.successMessage = '';
    this.reservationService.create(request).subscribe({
      next: () => {
        this.submitting = false;
        this.successMessage = 'Réservation créée avec succès.';
        this.load();
      },
      error: error => {
        this.submitting = false;
        this.formError = this.errorMessage(error);
      }
    });
  }

  statusLabel(status: ReservationStatus): string {
    const key: { [key in ReservationStatus]: string } = {
      EN_ATTENTE: 'reservation.status.pending', DISPONIBLE: 'reservation.status.available',
      ANNULEE: 'reservation.status.cancelled', EXPIREE: 'reservation.status.expired', HONOREE: 'reservation.status.honoured'
    };
    return this.language.translate(key[status]);
  }

  cancel(reservation: Reservation): void {
    if (!window.confirm(`Annuler la réservation du livre « ${this.bookName(reservation.livreId)} » ?`)) return;
    this.cancellingId = reservation.id;
    this.actionError = '';
    this.reservationService.cancel(reservation.id).subscribe({
      next: updated => {
        this.reservations = this.reservations.map(item => item.id === updated.id ? updated : item);
        this.cancellingId = null;
      },
      error: error => {
        this.cancellingId = null;
        this.actionError = this.errorMessage(error);
      }
    });
  }

  private bookName(id: number): string {
    const book = this.books.find(item => item.bookId === id);
    return book ? book.bookName : `#${id}`;
  }

  private errorMessage(error: HttpErrorResponse): string {
    if (error.status === 404) return error.error && error.error.message ? error.error.message : 'Le livre ou l’adhérent demandé est introuvable.';
    if (error.error && error.error.message) return error.error.message;
    return 'La demande n’a pas pu être traitée. Vérifiez que le serveur est disponible puis réessayez.';
  }
}
