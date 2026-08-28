import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservations-list',
  templateUrl: './reservations-list.component.html',
  styleUrls: ['./reservations-list.component.css']
})
export class ReservationsListComponent {

  @Input() reservations: Reservation[] = [];
  @Input() loading = false;
  @Input() errorMessage = '';
  @Input() statuts: { value: string; label: string }[] = [];
  @Input() statutFilter = '';
  @Input() isAdmin = false;

  @Output() statutFilterChange = new EventEmitter<string>();
  @Output() reservationCancelled = new EventEmitter<number>();

  onFilterChange(statut: string): void {
    this.statutFilter = statut;
    this.statutFilterChange.emit(statut);
  }

  annulerReservation(id: number): void {
    const confirmed = window.confirm('Êtes-vous sûr de vouloir annuler cette réservation ?');
    if (confirmed) {
      this.reservationCancelled.emit(id);
    }
  }

  canCancel(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }

  formatDate(date: Date): string {
    if (!date) return '';
    const d = new Date(date);
    return d.toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  }
}
