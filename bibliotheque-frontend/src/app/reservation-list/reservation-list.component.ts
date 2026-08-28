import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  @Input() reservations: Reservation[] = [];
  @Input() loading = false;
  @Input() error: string | null = null;
  @Input() currentFilter = 'TOUS';
  @Input() showCancelButtons = true;

  @Output() filterChange = new EventEmitter<string>();
  @Output() cancelReservation = new EventEmitter<number>();
  @Output() retryLoad = new EventEmitter<void>();

  statuts = ['TOUS', 'EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  getStatutClass(statut: string): string {
    switch (statut) {
      case 'EN_ATTENTE': return 'badge-waiting';
      case 'DISPONIBLE': return 'badge-available';
      case 'ANNULEE': return 'badge-cancelled';
      case 'EXPIREE': return 'badge-expired';
      case 'HONOREE': return 'badge-honored';
      default: return '';
    }
  }

  getStatutLabel(statut: string): string {
    switch (statut) {
      case 'EN_ATTENTE': return 'En attente';
      case 'DISPONIBLE': return 'Disponible';
      case 'ANNULEE': return 'Annulée';
      case 'EXPIREE': return 'Expirée';
      case 'HONOREE': return 'Honorée';
      default: return statut;
    }
  }

  canCancel(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }

  onCancel(id: number): void {
    if (confirm('Êtes-vous sûr de vouloir annuler cette réservation ?')) {
      this.cancelReservation.emit(id);
    }
  }

  onFilter(statut: string): void {
    this.filterChange.emit(statut);
  }

  formatDate(dateStr: string): string {
    if (!dateStr) return '—';
    const d = new Date(dateStr);
    return d.toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    });
  }

  onRetry(): void {
    this.retryLoad.emit();
  }
}
