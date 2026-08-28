import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin } from 'rxjs';
import { Books } from '../_model/books';
import { Reservation, ReservationRequest } from '../_model/reservation';
import { StatutReservation } from '../_model/statut-reservation';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservation-management',
  templateUrl: './reservation-management.component.html',
  styleUrls: ['./reservation-management.component.css']
})
export class ReservationManagementComponent implements OnInit {

  reservations: Reservation[] = [];
  books: Books[] = [];
  adherents: Users[] = [];
  selectedStatus = '';
  reservationsLoading = true;
  optionsLoading = true;
  reservationsErrorMessage = '';
  optionsErrorMessage = '';
  formErrorMessage = '';
  cancellationErrorMessage = '';
  readonly statuses = Object.values(StatutReservation);

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService
  ) { }

  ngOnInit(): void {
    this.loadReservations();
    this.loadFormOptions();
  }

  loadReservations(): void {
    this.reservationsLoading = true;
    this.reservationsErrorMessage = '';
    this.reservationService.getReservations(this.getStatusFilter()).subscribe({
      next: reservations => {
        this.reservations = reservations;
        this.reservationsLoading = false;
      },
      error: error => {
        this.reservationsErrorMessage = this.getErrorMessage(
          error,
          'Impossible de charger les réservations.'
        );
        this.reservationsLoading = false;
      }
    });
  }

  loadFormOptions(): void {
    this.optionsLoading = true;
    this.optionsErrorMessage = '';
    forkJoin({
      books: this.booksService.getBooksList(),
      users: this.usersService.getUsersList()
    }).subscribe({
      next: data => {
        this.books = data.books;
        this.adherents = data.users.filter(user => this.isAdherent(user));
        this.optionsLoading = false;
      },
      error: error => {
        this.optionsErrorMessage = this.getErrorMessage(
          error,
          'Impossible de charger les livres et les adhérents.'
        );
        this.optionsLoading = false;
      }
    });
  }

  onStatusChange(status: string): void {
    this.selectedStatus = status;
    this.loadReservations();
  }

  createReservation(request: ReservationRequest): void {
    this.formErrorMessage = '';
    this.reservationService.createReservation(request).subscribe({
      next: () => {
        this.selectedStatus = '';
        this.loadReservations();
      },
      error: error => this.formErrorMessage = this.getErrorMessage(
        error,
        'La réservation n’a pas pu être créée.',
        'Le livre ou l’adhérent sélectionné n’existe plus.'
      )
    });
  }

  cancelReservation(reservationId: number): void {
    this.cancellationErrorMessage = '';
    this.reservationService.cancelReservation(reservationId).subscribe({
      next: () => this.loadReservations(),
      error: error => this.cancellationErrorMessage = this.getErrorMessage(
        error,
        'L’annulation n’a pas pu être effectuée.',
        'Cette réservation n’existe plus.'
      )
    });
  }

  private getStatusFilter(): StatutReservation | undefined {
    return this.selectedStatus ? this.selectedStatus as StatutReservation : undefined;
  }

  private isAdherent(user: Users): boolean {
    return user.role && user.role.some((role: any) => role.roleName === 'User');
  }

  private getErrorMessage(error: HttpErrorResponse, fallback: string, notFoundFallback?: string): string {
    if (error.status === 0) {
      return 'Le serveur est injoignable. Vérifiez qu’il est démarré puis réessayez.';
    }
    if (error && error.error && typeof error.error.message === 'string') {
      return error.error.message;
    }
    if (error && typeof error.error === 'string' && error.error.trim()) {
      return error.error;
    }
    if (error.status === 404 && notFoundFallback) {
      return notFoundFallback;
    }
    if (error.status === 400) {
      return 'Les informations envoyées sont incomplètes ou invalides.';
    }
    return fallback;
  }
}
