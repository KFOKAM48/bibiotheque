import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { messageErreur } from '../_service/http-error';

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

  // Remplace le confirm() natif du navigateur par une boîte de dialogue de l'application.
  confirmOuverte: boolean = false;

  constructor(private reservationService: ReservationService) { }

  canCancel(): boolean {
    return this.reservation?.statut === 'EN_ATTENTE' || this.reservation?.statut === 'DISPONIBLE';
  }

  demanderAnnulation(): void {
    this.confirmOuverte = true;
  }

  fermerConfirmation(): void {
    this.confirmOuverte = false;
  }

  annuler(): void {
    this.confirmOuverte = false;
    this.loading = true;
    this.errorMessage = '';

    this.reservationService.annulerReservation(this.reservation.reservationId).subscribe(
      (data) => {
        this.loading = false;
        this.annulationEffectuee.emit();
      },
      (err) => {
        this.loading = false;
        this.errorMessage = messageErreur(err, "L'annulation n'a pas abouti. Réessayez.");
      }
    );
  }
}
