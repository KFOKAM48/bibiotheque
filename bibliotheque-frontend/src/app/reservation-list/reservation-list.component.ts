import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  @Input() reservations: Reservation[] = [];
  @Output() annuler = new EventEmitter<number>();

  confirmerAnnulation(reservation: Reservation): void {
    const message = `Voulez-vous vraiment annuler la réservation du livre "${reservation.livreNom}" ?`;
    if (confirm(message)) {
      this.annuler.emit(reservation.id);
    }
  }

  getStatutBadgeClass(statut: string): string {
    if (!statut) return 'badge bg-light text-dark';
    switch (statut.toString().trim().toUpperCase()) {
      case 'EN_ATTENTE': return 'badge bg-warning text-dark';
      case 'DISPONIBLE': return 'badge bg-success';
      case 'ANNULEE': return 'badge bg-secondary';
      case 'EXPIREE': return 'badge bg-danger';
      case 'HONOREE': return 'badge bg-info';
      default: return 'badge bg-light text-dark';
    }
  }

  peutAnnuler(statut: string): boolean {
    if (!statut) return false;
    const s = statut.toString().trim().toUpperCase();
    return s === 'EN_ATTENTE' || s === 'DISPONIBLE';
  }
}
