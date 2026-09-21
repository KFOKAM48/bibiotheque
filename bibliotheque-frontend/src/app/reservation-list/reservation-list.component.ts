import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { TranslationService } from '../_service/translation.service';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  constructor(public translate: TranslationService) {}

  @Input() reservations: Reservation[] = [];
  @Input() loading = false;
  @Input() error: string | null = null;

  @Output() cancel = new EventEmitter<number>();
  @Output() retry = new EventEmitter<void>();

  filterStatut = '';

  get filteredReservations(): Reservation[] {
    if (!this.filterStatut) {
      return this.reservations;
    }
    return this.reservations.filter(r => r.statut === this.filterStatut);
  }

  onConfirmCancel(id: number): void {
    if (confirm('Êtes-vous sûr de vouloir annuler cette réservation ?')) {
      this.cancel.emit(id);
    }
  }

  canCancel(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }
}
