import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservation-create',
  templateUrl: './reservation-create.component.html',
  styleUrls: ['./reservation-create.component.css']
})
export class ReservationCreateComponent implements OnInit, OnDestroy {

  books: Books[] = [];
  users: Users[] = [];

  livreId: number | null = null;
  adherentId: number | null = null;
  errorMessage = '';
  successMessage = '';
  private messageTimer: any;

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
    private router: Router
  ) { }

  ngOnDestroy(): void {
    if (this.messageTimer) clearTimeout(this.messageTimer);
  }

  private autoDismissMessage(): void {
    if (this.messageTimer) clearTimeout(this.messageTimer);
    this.messageTimer = setTimeout(() => {
      this.errorMessage = '';
      this.successMessage = '';
    }, 5000);
  }

  ngOnInit(): void {
    this.loadBooks();
    this.loadUsers();
  }

  loadBooks(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => this.books = data,
      error: () => {}
    });
  }

  loadUsers(): void {
    this.usersService.getUsersList().subscribe({
      next: (data) => this.users = data,
      error: () => {}
    });
  }

  get isFormValid(): boolean {
    return this.livreId !== null && this.adherentId !== null;
  }

  onSubmit(): void {
    if (!this.isFormValid) {
      return;
    }

    this.errorMessage = '';
    this.successMessage = '';

    this.reservationService.createReservation(this.livreId!, this.adherentId!).subscribe({
      next: () => {
        this.successMessage = 'Réservation créée avec succès.';
        this.livreId = null;
        this.adherentId = null;
        this.autoDismissMessage();
      },
      error: (error) => {
        if (error.status === 0) {
          this.errorMessage = 'Le serveur est injoignable.';
        } else if (error.status === 404) {
          this.errorMessage = error.error?.message || 'L\'identifiant fourni ne correspond à aucune ressource.';
        } else if (error.status === 409 || error.status === 400) {
          this.errorMessage = error.error?.message || 'Une erreur est survenue.';
        } else {
          this.errorMessage = 'Une erreur inattendue est survenue.';
        }
        this.autoDismissMessage();
      }
    });
  }

  goToReservations(): void {
    this.router.navigate(['/reservations']);
  }
}
