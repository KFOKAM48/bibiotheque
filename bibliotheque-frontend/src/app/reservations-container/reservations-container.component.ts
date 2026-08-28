import { Component, OnInit } from '@angular/core';
import { ReservationService } from '../_service/reservation.service';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { Reservation, ReservationRequest } from '../_model/reservation';
import { Books } from '../_model/books';
import { Users } from '../_model/users';

@Component({
  selector: 'app-reservations-container',
  templateUrl: './reservations-container.component.html',
  styleUrls: ['./reservations-container.component.css']
})
export class ReservationsContainerComponent implements OnInit {

  // État de la liste
  reservations: Reservation[] = [];
  loading: boolean = false;
  listError: string = '';
  filterStatut: string = '';

  // Données pour le formulaire
  books: Books[] = [];
  users: Users[] = [];

  // État du formulaire
  creating: boolean = false;
  formError: string = '';
  formSuccess: string = '';

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService
  ) { }

  ngOnInit(): void {
    this.loadReservations();
    this.loadFormData();
  }

  loadReservations(): void {
    this.loading = true;
    this.listError = '';
    this.reservationService.getReservationsList(undefined, this.filterStatut || undefined).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (error) => {
        console.error('Erreur chargement réservations:', error);
        if (error.status === 0) {
          this.listError = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          this.listError = 'Erreur lors du chargement des réservations. Veuillez réessayer.';
        }
        this.loading = false;
      }
    });
  }

  loadFormData(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => this.books = data,
      error: (error) => console.error('Erreur chargement livres:', error)
    });
    this.usersService.getUsersList().subscribe({
      next: (data) => this.users = data,
      error: (error) => console.error('Erreur chargement utilisateurs:', error)
    });
  }

  onFilterChange(statut: string): void {
    this.filterStatut = statut;
    this.loadReservations();
  }

  onCreateReservation(request: ReservationRequest): void {
    this.creating = true;
    this.formError = '';
    this.formSuccess = '';
    this.reservationService.createReservation(request).subscribe({
      next: () => {
        this.formSuccess = 'Réservation créée avec succès.';
        this.formError = '';
        this.creating = false;
        this.loadReservations();
        setTimeout(() => this.formSuccess = '', 3000);
      },
      error: (error) => {
        this.creating = false;
        this.formSuccess = '';
        if (error.error && error.error.message) {
          this.formError = error.error.message;
        } else if (error.error && typeof error.error === 'string') {
          this.formError = error.error;
        } else if (error.status === 400) {
          this.formError = 'Champs requis manquants. Veuillez remplir tous les champs.';
        } else if (error.status === 404) {
          this.formError = 'Livre ou adhérent introuvable.';
        } else if (error.status === 409) {
          this.formError = 'Conflit : cette opération ne peut pas être effectuée.';
        } else if (error.status === 0) {
          this.formError = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          this.formError = 'Erreur lors de la création de la réservation.';
        }
      }
    });
  }

  onCancelReservation(id: number): void {
    this.reservationService.annulerReservation(id).subscribe({
      next: () => {
        this.loadReservations();
      },
      error: (error) => {
        let message = 'Erreur lors de l\'annulation.';
        if (error.error && error.error.message) {
          message = error.error.message;
        } else if (error.status === 0) {
          message = 'Le serveur est injoignable.';
        }
        alert(message);
      }
    });
  }

  onDeleteReservation(id: number): void {
    this.reservationService.deleteReservation(id).subscribe({
      next: () => {
        this.loadReservations();
      },
      error: (error) => {
        console.error('Erreur suppression:', error);
        alert('Erreur lors de la suppression.');
      }
    });
  }

  onRetry(): void {
    this.loadReservations();
  }
}
