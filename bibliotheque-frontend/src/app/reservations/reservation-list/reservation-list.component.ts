import { Component, EventEmitter, Input, Output } from '@angular/core';
import { ReservationResponse, STATUTS_RESERVATION } from '../../_model/reservation';
import { fadeAnimation } from '../../_animations/route.animation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css'],
  animations: [fadeAnimation]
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

  // Pagination
  pagedReservations: ReservationResponse[] = [];
  currentPage = 1;
  pageSize = 5;

  // Confirm modal
  showCancelModal = false;
  cancelId: number | null = null;

  onStatutChange(statut: string) {
    this.selectedStatut = statut;
    this.currentPage = 1;
    this.statutChange.emit(statut);
  }

  openCancelModal(id: number) {
    this.cancelId = id;
    this.showCancelModal = true;
  }

  confirmCancel() {
    if (this.cancelId === null) return;
    this.annuler.emit(this.cancelId);
    this.showCancelModal = false;
    this.cancelId = null;
  }

  cancelAction() {
    this.showCancelModal = false;
    this.cancelId = null;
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

  // Pagination logic
  get filteredReservations(): ReservationResponse[] {
    return this.reservations;
  }

  updatePagedReservations() {
    const start = (this.currentPage - 1) * this.pageSize;
    this.pagedReservations = this.filteredReservations.slice(start, start + this.pageSize);
  }

  onPageChange(page: number) {
    this.currentPage = page;
    this.updatePagedReservations();
  }

  onPageSizeChange(size: number) {
    this.pageSize = size;
    this.currentPage = 1;
    this.updatePagedReservations();
  }

  ngOnChanges() {
    this.updatePagedReservations();
  }

  getCancelBookName(): string {
    if (this.cancelId === null) return '';
    const resa = this.reservations.find(r => r.id === this.cancelId);
    return resa ? resa.livreNom : '';
  }
}
