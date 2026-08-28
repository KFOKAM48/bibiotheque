import { Component, OnInit } from '@angular/core';
import { Reservation, StatutReservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent implements OnInit {

  reservations: Reservation[] = [];
  statuts = Object.values(StatutReservation);
  selectedStatut: string = '';
  errorMessage: string = '';

  // États de l'interface
  isLoading: boolean = false;
  hasError: boolean = false;
  isEmpty: boolean = false;

  // Dialog de confirmation annulation
  showConfirmDialog: boolean = false;
  reservationToCancel: Reservation | null = null;

  // Dialog de confirmation suppression
  showDeleteDialog: boolean = false;
  reservationToDelete: Reservation | null = null;

  // Dialog d'erreur
  showErrorDialog: boolean = false;
  errorDialogMessage: string = '';

  // Dialog de succès
  showSuccessDialog: boolean = false;
  successDialogMessage: string = '';

  constructor(
    private reservationService: ReservationService,
    private userAuthService: UserAuthService,
    public userService: UsersService
  ) { }

  ngOnInit(): void {
    this.loadReservations();
  }

  /**
   * Charger les réservations depuis l'API.
   */
  loadReservations(): void {
    this.isLoading = true;
    this.hasError = false;
    this.errorMessage = '';

    // Les users ne voient que leurs réservations, les admins voient tout
    const adherentId = this.userService.roleMatch(['Admin']) ? undefined : this.userAuthService.getUserId();

    this.reservationService.getReservations(this.selectedStatut || undefined, adherentId).subscribe({
      next: (data) => {
        this.reservations = data;
        this.isEmpty = data.length === 0;
        this.isLoading = false;
      },
      error: (error) => {
        this.hasError = true;
        this.isLoading = false;
        if (error.status === 0) {
          this.errorMessage = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          this.errorMessage = `Erreur ${error.status} : ${error.error?.erreur || error.error?.message || 'Une erreur est survenue'}`;
        }
      }
    });
  }

  /**
   * Filtrer par statut.
   */
  onStatutChange(): void {
    this.loadReservations();
  }

  /**
   * Ouvrir le dialog de confirmation pour annulation.
   */
  openCancelDialog(reservation: Reservation): void {
    this.reservationToCancel = reservation;
    this.showConfirmDialog = true;
  }

  /**
   * Confirmer l'annulation.
   */
  confirmCancel(): void {
    if (!this.reservationToCancel) return;

    const reservation = this.reservationToCancel;
    this.showConfirmDialog = false;
    this.reservationToCancel = null;

    this.reservationService.annulerReservation(reservation.reservationId).subscribe({
      next: (updated) => {
        const index = this.reservations.findIndex(r => r.reservationId === updated.reservationId);
        if (index !== -1) {
          this.reservations[index].statut = updated.statut;
        }
        this.successDialogMessage = `Réservation du livre "${reservation.livreNom}" annulée avec succès.`;
        this.showSuccessDialog = true;
      },
      error: (error) => {
        let message = 'Erreur lors de l\'annulation';
        if (error.status === 409) {
          message = error.error?.erreur || error.error?.message || 'Impossible d\'annuler cette réservation';
        } else if (error.status === 404) {
          message = 'Réservation introuvable';
        } else if (error.status === 0) {
          message = 'Le serveur est injoignable.';
        } else {
          message = error.error?.erreur || error.error?.message || 'Une erreur est survenue';
        }
        this.errorDialogMessage = message;
        this.showErrorDialog = true;
      }
    });
  }

  /**
   * Annuler le dialog de confirmation.
   */
  cancelDialog(): void {
    this.showConfirmDialog = false;
    this.reservationToCancel = null;
  }

  /**
   * Ouvrir le dialog de confirmation pour suppression.
   */
  openDeleteDialog(reservation: Reservation): void {
    this.reservationToDelete = reservation;
    this.showDeleteDialog = true;
  }

  /**
   * Confirmer la suppression.
   */
  confirmDelete(): void {
    if (!this.reservationToDelete) return;

    const reservation = this.reservationToDelete;
    this.showDeleteDialog = false;
    this.reservationToDelete = null;

    this.reservationService.deleteReservation(reservation.reservationId).subscribe({
      next: () => {
        this.reservations = this.reservations.filter(r => r.reservationId !== reservation.reservationId);
        this.isEmpty = this.reservations.length === 0;
        this.successDialogMessage = `Réservation du livre "${reservation.livreNom}" supprimée définitivement.`;
        this.showSuccessDialog = true;
      },
      error: (error) => {
        let message = 'Erreur lors de la suppression';
        if (error.status === 404) {
          message = 'Réservation introuvable';
        } else if (error.status === 0) {
          message = 'Le serveur est injoignable.';
        } else {
          message = error.error?.erreur || error.error?.message || 'Une erreur est survenue';
        }
        this.errorDialogMessage = message;
        this.showErrorDialog = true;
      }
    });
  }

  /**
   * Annuler le dialog de suppression.
   */
  cancelDeleteDialog(): void {
    this.showDeleteDialog = false;
    this.reservationToDelete = null;
  }

  /**
   * Fermer le dialog d'erreur.
   */
  closeErrorDialog(): void {
    this.showErrorDialog = false;
    this.errorDialogMessage = '';
  }

  /**
   * Fermer le dialog de succès.
   */
  closeSuccessDialog(): void {
    this.showSuccessDialog = false;
    this.successDialogMessage = '';
  }

  /**
   * Vérifier si le bouton annuler doit être affiché.
   */
  canAnnuler(statut: StatutReservation): boolean {
    return statut === StatutReservation.EN_ATTENTE || statut === StatutReservation.DISPONIBLE;
  }

  /**
   * Formater une date en français.
   */
  formatDate(date: Date): string {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }
}
