import { Component, EventEmitter, Input, Output } from '@angular/core';
import { ReservationResponse, STATUTS_RESERVATION } from '../../_model/reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  @Input() reservations: ReservationResponse[] = [];
  @Input() loading: boolean = false;
  @Input() error: string | null = null;
  @Input() annulationError: string | null = null;
  @Input() cancellingId: number | null = null;

  @Output() statutChange = new EventEmitter<string>();
  @Output() annuler = new EventEmitter<number>();
  @Output() retry = new EventEmitter<void>();
  @Output() clearAnnulationError = new EventEmitter<void>();

  statuts = STATUTS_RESERVATION;
  selectedStatut: string = '';

  onStatutChange(statut: string) {
    this.selectedStatut = statut;
    this.statutChange.emit(statut);
  }

  onAnnuler(id: number) {
    if (confirm('Êtes-vous sûr de vouloir annuler cette réservation ?')) {
      this.annuler.emit(id);
    }
  }

  isCancelling(id: number): boolean {
    return this.cancellingId === id;
  }

  clearError() {
    this.clearAnnulationError.emit();
  }

  canAnnuler(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }

  formatDate(date: Date): string {
    if (!date) return '';
    const d = new Date(date);
    return d.toLocaleDateString('fr-FR');
  }

  getStatutClass(statut: string): string {
    switch (statut) {
      case 'EN_ATTENTE': return 'badge bg-warning text-dark';
      case 'DISPONIBLE': return 'badge bg-success';
      case 'ANNULEE': return 'badge bg-secondary';
      case 'EXPIREE': return 'badge bg-danger';
      case 'HONOREE': return 'badge bg-primary';
      default: return 'badge bg-light text-dark';
    }
  }
}
