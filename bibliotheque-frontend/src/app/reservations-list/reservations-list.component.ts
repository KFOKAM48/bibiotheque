import { Component, EventEmitter, Input, Output } from '@angular/core';
import {
  FiltreStatut,
  LIBELLES_STATUT,
  Reservation,
  ReservationStatut,
  STATUTS,
  STATUTS_ANNULABLES,
} from '../_model/reservation';

/**
 * Affichage de la liste des reservations : tableau, filtre par statut, action
 * d'annulation de ligne.
 *
 * <p>Composant de presentation : il n'injecte aucun service, ne connait pas
 * l'API et ne decide de rien. Il recoit son etat par @Input et remonte des
 * intentions par @Output ; le conteneur tranche.
 */
@Component({
  standalone: false,
  selector: 'app-reservations-list',
  templateUrl: './reservations-list.component.html',
  styleUrls: ['./reservations-list.component.css']
})
export class ReservationsListComponent {

  @Input() reservations: Reservation[] = [];
  @Input() chargement = false;
  @Input() erreur: string | null = null;
  @Input() filtre: FiltreStatut = 'TOUS';
  /** Identifiant de la ligne dont l'annulation est en cours, s'il y en a une. */
  @Input() annulationEnCours: number | null = null;

  @Output() filtreChange = new EventEmitter<FiltreStatut>();
  @Output() annuler = new EventEmitter<Reservation>();
  @Output() reessayer = new EventEmitter<void>();

  readonly statuts = STATUTS;
  readonly libelles = LIBELLES_STATUT;

  /** RG-05 : l'action n'est proposee que sur EN_ATTENTE et DISPONIBLE. */
  estAnnulable(reservation: Reservation): boolean {
    return STATUTS_ANNULABLES.includes(reservation.statut);
  }

  /**
   * Demande confirmation avant de remonter l'intention.
   *
   * <p>La confirmation vit ici, au plus pres du geste : le conteneur ne recoit
   * que des demandes deja confirmees. window.confirm et non alert() — ce dernier
   * est proscrit par la consigne, et n'aurait de toute facon rien confirme.
   */
  demanderAnnulation(reservation: Reservation): void {
    const message =
      `Annuler la réservation de « ${reservation.livreNom} » ` +
      `pour ${reservation.adherentNom} ?`;
    if (window.confirm(message)) {
      this.annuler.emit(reservation);
    }
  }

  surChangementDeFiltre(valeur: FiltreStatut): void {
    this.filtreChange.emit(valeur);
  }

  /** Couleur du badge de statut. Neutre par defaut plutot qu'absente. */
  classeBadge(statut: ReservationStatut): string {
    switch (statut) {
      case 'EN_ATTENTE': return 'bg-warning text-dark';
      case 'DISPONIBLE': return 'bg-success';
      case 'ANNULEE': return 'bg-secondary';
      case 'EXPIREE': return 'bg-dark border border-secondary';
      case 'HONOREE': return 'bg-primary';
      default: return 'bg-secondary';
    }
  }

  /** Evite de reconstruire toutes les lignes a chaque rafraichissement. */
  suivreParId(_index: number, reservation: Reservation): number {
    return reservation.reservationId;
  }
}
