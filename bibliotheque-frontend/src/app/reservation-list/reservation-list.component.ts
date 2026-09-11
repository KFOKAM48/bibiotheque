import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent {

  @Input() reservations: Reservation[] = [];
  @Output() reservationAnnulee = new EventEmitter<void>();

  annulationEnCours: number | null = null;

  constructor(private reservationService: ReservationService) { }

  peutAnnuler(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }

  // Afficher une pop-up d'erreur
  afficherPopUpErreur(message: string): void {
    alert(`❌ Erreur\n\n${message}`);
  }

  // Afficher une pop-up de succès
  afficherPopUpSucces(message: string): void {
    alert(`✅ Succès\n\n${message}`);
  }

  // Afficher une pop-up de confirmation
  afficherPopUpConfirmation(livreTitre: string): boolean {
    return confirm(`⚠️ Confirmation\n\nVoulez-vous vraiment annuler la réservation du livre "${livreTitre}" ?`);
  }

  annulerReservation(id: number, livreTitre: string): void {
    // Demander confirmation avec pop-up
    const confirmation = this.afficherPopUpConfirmation(livreTitre);

    if (!confirmation) {
      return;
    }

    this.annulationEnCours = id;

    this.reservationService.annulerReservation(id).subscribe({
      next: () => {
        this.annulationEnCours = null;
        this.afficherPopUpSucces('Réservation annulée avec succès !');
        this.reservationAnnulee.emit();
      },
      error: (err) => {
        this.annulationEnCours = null;

        // GESTION DES ERREURS
        if (err.status === 409) {
          const message = err.error || 'Règle de gestion violée.';
          let titre = '📖 Règle de gestion';
          if (message.includes('RG-05')) titre = '📖 Règle RG-05 : Annulation impossible';
          if (message.includes('RG-06')) titre = '📖 Règle RG-06 : Réservation terminée';
          this.afficherPopUpErreur(`${titre}\n\n${message}`);
        } else if (err.status === 404) {
          this.afficherPopUpErreur('Réservation non trouvée.');
        } else if (err.status === 403) {
          this.afficherPopUpErreur('Accès interdit. Veuillez vous reconnecter.');
        } else if (err.status === 500) {
          this.afficherPopUpErreur('Erreur serveur. Veuillez réessayer plus tard.');
        } else {
          this.afficherPopUpErreur('Erreur lors de l\'annulation. Veuillez réessayer.');
        }

        console.error('Erreur annulation:', err);
      }
    });
  }
}
