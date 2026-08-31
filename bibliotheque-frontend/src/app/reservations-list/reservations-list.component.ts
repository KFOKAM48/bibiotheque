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

  /**
   * Lignes du squelette de chargement.
   *
   * <p>Champ figé plutôt que tableau littéral dans le gabarit : une nouvelle
   * référence à chaque cycle de détection ferait reconstruire les éléments du
   * `*ngFor`, et l'animation du squelette repartirait de zéro à chaque passage.
   */
  readonly squelettes = [1, 2, 3, 4];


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

  /** Réservation visée par la modale de confirmation, s'il y en a une. */
  reservationAAnnuler: Reservation | null = null;

  /** RG-05 : l'action n'est proposee que sur EN_ATTENTE et DISPONIBLE. */
  estAnnulable(reservation: Reservation): boolean {
    return STATUTS_ANNULABLES.includes(reservation.statut);
  }

  /**
   * Ouvre la confirmation. Elle vit ici, au plus près du geste : le conteneur
   * ne reçoit que des demandes déjà confirmées.
   *
   * <p>La boîte de dialogue de l'application remplace `window.confirm`, que la
   * consigne proscrit : la version native ne se met pas en forme, ne peut pas
   * distinguer visuellement une action destructive, et fige le navigateur.
   */
  demanderAnnulation(reservation: Reservation): void {
    this.reservationAAnnuler = reservation;
  }

  fermerConfirmation(): void {
    if (this.annulationEnCours === null) {
      this.reservationAAnnuler = null;
    }
  }

  confirmerAnnulation(): void {
    if (this.reservationAAnnuler) {
      this.annuler.emit(this.reservationAAnnuler);
      this.reservationAAnnuler = null;
    }
  }

  /** Texte de la confirmation, construit hors du template pour rester lisible. */
  get messageConfirmation(): string {
    const reservation = this.reservationAAnnuler;
    if (!reservation) {
      return '';
    }
    return `La réservation de « ${reservation.livreNom} » pour ${reservation.adherentNom} `
      + `passera au statut Annulée. Elle ne pourra plus changer d'état ensuite (RG-06).`;
  }

  surChangementDeFiltre(valeur: FiltreStatut): void {
    this.filtreChange.emit(valeur);
  }

  /**
   * Couleur du badge de statut.
   *
   * <p>Le libellé accompagne toujours la pastille : l'information ne repose
   * jamais sur la seule couleur.
   */
  classeBadge(statut: ReservationStatut): string {
    switch (statut) {
      case 'EN_ATTENTE': return 'ds-badge--warning';
      case 'DISPONIBLE': return 'ds-badge--success';
      case 'ANNULEE': return 'ds-badge--neutral';
      case 'EXPIREE': return 'ds-badge--danger';
      case 'HONOREE': return 'ds-badge--primary';
      default: return 'ds-badge--neutral';
    }
  }

  /** Evite de reconstruire toutes les lignes a chaque rafraichissement. */
  suivreParId(_index: number, reservation: Reservation): number {
    return reservation.reservationId;
  }
}
