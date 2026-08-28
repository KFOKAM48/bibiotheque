import { Component, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import { Books } from '../_model/books';
import { Reservation } from '../_model/reservation';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit {

  reservations: Reservation[] = [];
  books: Books[] = [];
  users: Users[] = [];

  statutFilter: string = 'TOUS';

  loading: boolean = false;
  errorMessage: string = '';

  loadingForm: boolean = false;
  formError: string = '';

  annulationError: string = '';

  readonly STATUTS = ['TOUS', 'EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
  ) { }

  ngOnInit(): void {
    this.chargerReservations();
    this.chargerFormulaire();
  }

  chargerReservations(): void {
    this.loading = true;
    this.errorMessage = '';
    this.reservationService.getReservations(this.statutFilter).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.reservations = [];
        if (err.status === 0) {
          this.errorMessage = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          const msg = err.error?.message || 'Une erreur est survenue.';
          this.errorMessage = `[Erreur ${err.status}] ${msg}`;
        }
      }
    });
  }

  chargerFormulaire(): void {
    this.loadingForm = true;
    forkJoin({
      books: this.booksService.getBooksList(),
      users: this.usersService.getUsersList()
    }).subscribe({
      next: (result) => {
        this.books = result.books;
        this.users = result.users;
        this.loadingForm = false;
      },
      error: (err) => {
        this.loadingForm = false;
      }
    });
  }

  onStatutChange(statut: string): void {
    this.statutFilter = statut;
    this.chargerReservations();
  }

  onReservationCreee(): void {
    this.formError = '';
    this.chargerReservations();
  }

  onErreurCreation(message: string): void {
    this.formError = message;
  }

  onAnnulation(id: number): void {
    this.annulationError = '';
    this.reservationService.annulerReservation(id).subscribe({
      next: () => {
        this.chargerReservations();
      },
      error: (err) => {
        if (err.status === 409) {
          const msg = err.error?.message || 'Impossible d\'annuler cette réservation.';
          this.annulationError = `[Erreur 409 - Conflit] ${msg}`;
        } else if (err.status === 404) {
          const msg = err.error?.message || 'Réservation introuvable.';
          this.annulationError = `[Erreur 404 - Non trouvé] ${msg}`;
        } else if (err.status === 0) {
          this.annulationError = '[Erreur réseau] Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          const msg = err.error?.message || 'Une erreur est survenue.';
          this.annulationError = `[Erreur ${err.status}] ${msg}`;
        }
      }
    });
  }

  fermerErreurAnnulation(): void {
    this.annulationError = '';
  }
}
