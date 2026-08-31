import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { ReservationRequest } from '../_model/reservation';
import { Users } from '../_model/users';

/**
 * Formulaire de creation d'une reservation : un livre, un adherent.
 *
 * <p>Comme le composant liste, il n'injecte aucun service : les deux listes
 * deroulantes lui sont fournies par le conteneur, et la soumission n'est qu'une
 * intention emise.
 */
@Component({
  standalone: false,
  selector: 'app-create-reservation',
  templateUrl: './create-reservation.component.html',
  styleUrls: ['./create-reservation.component.css']
})
export class CreateReservationComponent {

  @Input() livres: Books[] = [];
  @Input() adherents: Users[] = [];
  /** Message metier renvoye par le serveur au dernier essai (409, 400, 404). */
  @Input() erreur: string | null = null;
  @Input() envoiEnCours = false;
  /** Vrai tant que les deux listes deroulantes n'ont pas ete recuperees. */
  @Input() referentielsEnChargement = false;

  @Output() creer = new EventEmitter<ReservationRequest>();

  livreId: number | null = null;
  adherentId: number | null = null;

  /**
   * Le bouton reste inerte tant que les deux selections ne sont pas faites, et
   * pendant l'envoi — sans quoi un double clic creerait deux reservations, dont
   * la seconde se heurterait a RG-02.
   */
  get soumissionPossible(): boolean {
    return this.livreId !== null
      && this.adherentId !== null
      && !this.envoiEnCours
      && !this.referentielsEnChargement;
  }

  /** Les champs sont inertes pendant l'envoi comme pendant le chargement. */
  get champsInertes(): boolean {
    return this.envoiEnCours || this.referentielsEnChargement;
  }

  soumettre(): void {
    if (!this.soumissionPossible) {
      return;
    }
    this.creer.emit({
      livreId: this.livreId as number,
      adherentId: this.adherentId as number,
    });
  }

  /**
   * Mention de disponibilite accolee au titre dans la liste deroulante.
   *
   * <p>Elle dit d'un coup d'oeil quels livres sont reservables : RG-01 ne
   * l'autorise que sur un titre sans exemplaire disponible. Le calcul est ici
   * plutot que dans le template — `noOfCopies` peut etre nul, et un test de
   * nullite reparti sur deux `ng-container` se prete mal a la lecture.
   */
  suffixeDisponibilite(livre: Books): string {
    const exemplaires = livre.noOfCopies ?? 0;
    return exemplaires > 0
      ? ` — ${exemplaires} exemplaire${exemplaires > 1 ? 's' : ''} en rayon`
      : ' — aucun exemplaire, réservable';
  }

  /** Appele par le conteneur apres une creation reussie. */
  reinitialiser(): void {
    this.livreId = null;
    this.adherentId = null;
  }
}
