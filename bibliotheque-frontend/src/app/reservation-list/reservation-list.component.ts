import { Component, Input, Output, EventEmitter } from '@angular/core';
import { ReservationDTO } from '../_model/reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css'],
})
export class ReservationListComponent {
  @Input() reservations: ReservationDTO[] = [];
  @Input() statutFilter = '';
  @Input() cancelError: string | null = null;
  @Output() filterChange = new EventEmitter<string>();
  @Output() cancel = new EventEmitter<ReservationDTO>();

  statuts = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  get isEmpty(): boolean {
    return this.reservations.length === 0;
  }

  onFilterSelect(statut: string): void {
    this.filterChange.emit(statut);
  }

  canCancel(reservation: ReservationDTO): boolean {
    return (
      reservation.statut === 'EN_ATTENTE' || reservation.statut === 'DISPONIBLE'
    );
  }

  onCancelClick(reservation: ReservationDTO): void {
    this.cancel.emit(reservation);
  }
}
