import { Component, OnInit } from '@angular/core';
import { Books } from '../../_model/books';
import { Users } from '../../_model/users';
import { ReservationResponse } from '../../_model/reservation';
import { ReservationService } from '../../_service/reservation.service';
import { BooksService } from '../../_service/books.service';
import { UsersService } from '../../_service/users.service';

@Component({
  selector: 'app-reservation-container',
  templateUrl: './reservation-container.component.html',
  styleUrls: ['./reservation-container.component.css']
})
export class ReservationContainerComponent implements OnInit {

  reservations: ReservationResponse[] = [];
  livres: Books[] = [];
  adherents: Users[] = [];

  loading: boolean = false;
  error: string | null = null;

  currentStatut: string = '';
  annulationError: string | null = null;
  cancellingId: number | null = null;

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService
  ) { }

  ngOnInit(): void {
    this.loadData();
  }

  loadData() {
    this.loadReservations();
    this.loadLivres();
    this.loadAdherents();
  }

  loadReservations(statut?: string) {
    this.loading = true;
    this.error = null;
    this.reservationService.getAll(statut).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Le serveur est inaccessible. Veuillez réessayer plus tard.';
        this.loading = false;
      }
    });
  }

  loadLivres() {
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.livres = data;
      },
      error: () => {
        // Silencieux — les livres sont pour les dropdowns
      }
    });
  }

  loadAdherents() {
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.adherents = data;
      },
      error: () => {
        // Silencieux — les adhérents sont pour les dropdowns
      }
    });
  }

  onStatutChange(statut: string) {
    this.currentStatut = statut;
    this.loadReservations(statut || undefined);
  }

  onCreated() {
    this.loadReservations(this.currentStatut || undefined);
  }

  onAnnuler(id: number) {
    this.annulationError = null;
    this.cancellingId = id;
    this.reservationService.annuler(id).subscribe({
      next: () => {
        this.cancellingId = null;
        this.loadReservations(this.currentStatut || undefined);
      },
      error: (err) => {
        this.cancellingId = null;
        if (err.status === 0) {
          this.annulationError = 'Le serveur est inaccessible. Veuillez réessayer plus tard.';
        } else {
          this.annulationError = err.error?.message || 'Erreur lors de l\'annulation.';
        }
      }
    });
  }

  clearAnnulationError() {
    this.annulationError = null;
  }

  retry() {
    this.loadReservations(this.currentStatut || undefined);
  }
}
