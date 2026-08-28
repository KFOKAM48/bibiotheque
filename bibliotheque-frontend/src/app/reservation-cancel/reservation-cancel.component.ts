import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-cancel',
  templateUrl: './reservation-cancel.component.html',
  styleUrls: ['./reservation-cancel.component.css']
})
export class ReservationCancelComponent {

  @Input() reservation!: Reservation;
  @Output() annulationEffectuee = new EventEmitter<void>();

  loading: boolean = false;
  errorMessage: string = '';

  constructor(private reservationService: ReservationService) { }

  canCancel(): boolean {
    return this.reservation?.statut === 'EN_ATTENTE' || this.reservation?.statut === 'DISPONIBLE';
  }

  annuler(): void {
    const confirmation = confirm('Êtes-vous sûr de vouloir annuler cette réservation ?');
    if (!confirmation) {
      return;
    }

    this.loading = true;
    this.errorMessage = '';

    this.reservationService.annulerReservation(this.reservation.reservationId).subscribe(
      (data) => {
        this.loading = false;
        this.annulationEffectuee.emit();
      },
      (err) => {
        this.loading = false;
        if (err.status === 409) {
          this.errorMessage = err.error?.message || 'Impossible d\'annuler cette réservation.';
        } else if (err.status === 404) {
          this.errorMessage = 'Réservation introuvable.';
        } else {
          this.errorMessage = 'Une erreur est survenue lors de l\'annulation.';
        }
      }
    );
  }
}
