import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservations-list',
  templateUrl: './reservations-list.component.html',
  styleUrls: ['./reservations-list.component.css']
})
export class ReservationsListComponent {

  @Input() reservations: Reservation[] = [];
  @Output() cancelReservation = new EventEmitter<number>();
  @Output() deleteReservation = new EventEmitter<number>();

  onCancel(id: number): void {
    if (confirm('Êtes-vous sûr de vouloir annuler cette réservation ?')) {
      this.cancelReservation.emit(id);
    }
  }

  onDelete(id: number): void {
    if (confirm('Êtes-vous sûr de vouloir supprimer cette réservation ?')) {
      this.deleteReservation.emit(id);
    }
  }
}
