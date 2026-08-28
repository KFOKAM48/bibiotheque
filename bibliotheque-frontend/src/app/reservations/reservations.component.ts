import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ReservationDTO, ReservationCreateDTO } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css'],
})
export class ReservationsComponent implements OnInit {
  reservations: ReservationDTO[] = [];
  books: Books[] = [];
  adherents: Users[] = [];

  statutFilter = '';

  loading = false;
  loadError: string | null = null;

  creating = false;
  createError: string | null = null;

  cancelError: string | null = null;

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
  ) {}

  ngOnInit(): void {
    this.loadReservations();
    this.loadFormData();
  }

  loadReservations(): void {
    this.loading = true;
    this.loadError = null;
    this.reservationService
      .getReservations(this.statutFilter || undefined)
      .subscribe({
        next: (data) => {
          this.reservations = data;
          this.loading = false;
        },
        error: (err: HttpErrorResponse) => {
          this.loadError = this.extractErrorMessage(
            err,
            'Impossible de charger les réservations.',
          );
          this.loading = false;
        },
      });
  }

  private loadFormData(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => (this.books = data),
      error: () => (this.books = []),
    });
    this.usersService.getUsersList().subscribe({
      next: (data) =>
        (this.adherents = data.filter((u) => this.hasRole(u, 'User'))),
      error: () => (this.adherents = []),
    });
  }

  private hasRole(user: Users, roleName: string): boolean {
    return (
      Array.isArray(user.role) &&
      user.role.some((r: any) => r.roleName === roleName)
    );
  }

  onFilterChange(statut: string): void {
    this.statutFilter = statut;
    this.loadReservations();
  }

  onCreate(dto: ReservationCreateDTO): void {
    this.creating = true;
    this.createError = null;
    this.reservationService.createReservation(dto).subscribe({
      next: () => {
        this.creating = false;
        this.loadReservations();
      },
      error: (err: HttpErrorResponse) => {
        this.creating = false;
        this.createError = this.extractErrorMessage(
          err,
          'La création de la réservation a échoué.',
        );
      },
    });
  }

  onCancel(reservation: ReservationDTO): void {
    const confirmed = window.confirm(
      `Annuler la réservation de "${reservation.livreNom}" pour ${reservation.adherentUsername} ?`,
    );
    if (!confirmed) {
      return;
    }
    this.cancelError = null;
    this.reservationService.cancelReservation(reservation.id).subscribe({
      next: (updated) => {
        const index = this.reservations.findIndex((r) => r.id === updated.id);
        if (index !== -1) {
          this.reservations[index] = updated;
        }
      },
      error: (err: HttpErrorResponse) => {
        this.cancelError = this.extractErrorMessage(
          err,
          "Impossible d'annuler cette réservation.",
        );
      },
    });
  }

  private extractErrorMessage(
    err: HttpErrorResponse,
    fallback: string,
  ): string {
    if (err.status === 0) {
      return "Le serveur est injoignable. Vérifiez qu'il est démarré.";
    }
    if (err.error && err.error.message) {
      return err.error.message;
    }
    return fallback;
  }
}
