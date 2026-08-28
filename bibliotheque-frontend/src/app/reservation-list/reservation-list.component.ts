import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { StatutReservation } from '../_model/statut-reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  @Input() reservations: Reservation[] = [];
  @Output() cancelled = new EventEmitter<number>();

  canCancel(reservation: Reservation): boolean {
    return reservation.statut === StatutReservation.EN_ATTENTE
      || reservation.statut === StatutReservation.DISPONIBLE;
  }

  cancel(reservation: Reservation): void {
    if (reservation.id && window.confirm('Confirmer l’annulation de cette réservation ?')) {
      this.cancelled.emit(reservation.id);
    }
  }
}
