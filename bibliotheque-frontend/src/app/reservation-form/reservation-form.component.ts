import { Component, OnInit, Output, EventEmitter } from '@angular/core';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { ReservationRequest } from '../_model/reservation';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  @Output() reservationCreee = new EventEmitter<void>();

  books: Books[] = [];
  users: Users[] = [];
  reservation: ReservationRequest = new ReservationRequest();
  loading: boolean = false;
  errorMessage: string = '';
  successMessage: string = '';

  constructor(
    private booksService: BooksService,
    private usersService: UsersService,
    private reservationService: ReservationService
  ) { }

  ngOnInit(): void {
    this.loadBooks();
    this.loadUsers();
  }

  loadBooks(): void {
    this.booksService.getBooksList().subscribe(
      (data) => {
        this.books = data;
      },
      (err) => {
        console.error('Erreur lors du chargement des livres', err);
      }
    );
  }

  loadUsers(): void {
    this.usersService.getUsersList().subscribe(
      (data) => {
        this.users = data;
      },
      (err) => {
        console.error('Erreur lors du chargement des utilisateurs', err);
      }
    );
  }

  isFormValid(): boolean {
    return this.reservation.livreId !== null &&
           this.reservation.livreId !== undefined &&
           this.reservation.adherentId !== null &&
           this.reservation.adherentId !== undefined;
  }

  onSubmit(): void {
    if (!this.isFormValid()) {
      this.errorMessage = 'Veuillez sélectionner un livre et un adhérent.';
      return;
    }

    this.loading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.reservationService.createReservation(this.reservation).subscribe(
      (data) => {
        this.successMessage = 'Réservation créée avec succès !';
        this.loading = false;
        this.reservation = new ReservationRequest();
        this.reservationCreee.emit();
      },
      (err) => {
        this.loading = false;
        if (err.status === 409) {
          this.errorMessage = err.error?.message || 'Une réservation existe déjà pour ce livre.';
        } else if (err.status === 400) {
          this.errorMessage = err.error?.message || 'Champs manquants ou invalides.';
        } else if (err.status === 404) {
          this.errorMessage = err.error?.message || 'Livre ou adhérent introuvable.';
        } else {
          this.errorMessage = 'Une erreur est survenue. Veuillez réessayer.';
        }
      }
    );
  }
}
