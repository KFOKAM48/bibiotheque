import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Reservation, StatutReservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent implements OnInit {

  reservations: Reservation[] = [];

  loading = false;
  errorMessage: string | null = null;

  selectedStatut: StatutReservation | '' = '';

  // Message de refus (409) affiché après une tentative d'annulation.
  cancelErrorMessage: string | null = null;

  statuts: StatutReservation[] = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  constructor(private reservationService: ReservationService) { }

  ngOnInit(): void {
    this.loadReservations();
  }

  loadReservations(): void {
    this.loading = true;
    this.errorMessage = null;

    this.reservationService.getReservations(this.selectedStatut).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.loading = false;
        this.errorMessage = "Impossible de contacter le serveur. Vérifiez votre connexion et réessayez.";
      }
    });
  }

  onFilterChange(): void {
    this.loadReservations();
  }

  onReservationCreated(reservation: Reservation): void {
    // On recharge pour garder le filtre courant cohérent avec le serveur.
    this.loadReservations();
  }

  onCancelRequested(reservation: Reservation): void {
    this.cancelErrorMessage = null;

    this.reservationService.cancelReservation(reservation.id).subscribe({
      next: () => {
        this.loadReservations();
      },
      error: (err: HttpErrorResponse) => {
        this.cancelErrorMessage = err.error?.message
          ?? "Une erreur est survenue lors de l'annulation.";
      }
    });
  }
}
