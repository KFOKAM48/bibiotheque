import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservation-table',
  templateUrl: './reservation-table.component.html',
  styleUrls: ['./reservation-table.component.css']
})
export class ReservationTableComponent {

  @Input() reservations: Reservation[] = [];
  @Output() cancelRequested = new EventEmitter<Reservation>();

  // Annulation possible seulement pour ces deux statuts (RG-05 côté backend).
  canCancel(res: Reservation): boolean {
    return res.statut === 'EN_ATTENTE' || res.statut === 'DISPONIBLE';
  }

  onCancelClick(res: Reservation): void {
    const confirmed = confirm(
      `Confirmez-vous l'annulation de la réservation de "${res.livreNom}" pour ${res.adherentNom} ?`
    );
    if (confirmed) {
      this.cancelRequested.emit(res);
    }
  }
}
