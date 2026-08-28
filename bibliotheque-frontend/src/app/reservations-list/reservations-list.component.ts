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

  // Modal confirmation state
  showModal: boolean = false;
  modalTitle: string = '';
  modalMessage: string = '';
  modalType: 'cancel' | 'delete' = 'cancel';
  selectedId: number | null = null;

  onCancel(id: number): void {
    this.modalType = 'cancel';
    this.selectedId = id;
    this.modalTitle = 'Annuler la réservation';
    this.modalMessage = 'Êtes-vous sûr de vouloir annuler cette réservation ?';
    this.showModal = true;
  }

  onDelete(id: number): void {
    this.modalType = 'delete';
    this.selectedId = id;
    this.modalTitle = 'Supprimer la réservation';
    this.modalMessage = 'Êtes-vous sûr de vouloir supprimer cette réservation ? Cette action est irréversible.';
    this.showModal = true;
  }

  onConfirm(): void {
    if (this.selectedId === null) return;
    if (this.modalType === 'cancel') {
      this.cancelReservation.emit(this.selectedId);
    } else {
      this.deleteReservation.emit(this.selectedId);
    }
    this.closeModal();
  }

  closeModal(): void {
    this.showModal = false;
    this.selectedId = null;
    this.modalTitle = '';
    this.modalMessage = '';
  }
}
