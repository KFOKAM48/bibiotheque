import { Component, EventEmitter, Input, Output } from '@angular/core';
import { ReservationService } from '../../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent {

  @Input() livres: any[] = [];
  @Input() adherents: any[] = [];
  @Output() reservationCreee = new EventEmitter<void>();

  livreId: number | null = null;
  adherentId: number | null = null;
  messageErreur: string = '';

  constructor(private reservationService: ReservationService) { }

  get formulaireValide(): boolean {
    return this.livreId !== null && this.adherentId !== null;
  }

  soumettre(): void {
    this.messageErreur = '';

    this.reservationService.creerReservation(this.livreId!, this.adherentId!).subscribe({
      next: () => {
        this.livreId = null;
        this.adherentId = null;
        this.reservationCreee.emit();
      },
      error: (err) => {
        this.messageErreur = this.interpreterErreur(err);
      }
    });
  }

  private interpreterErreur(err: any): string {
    if (err.status === 400) {
      return err.error?.message || "Champ manquant ou invalide.";
    }
    if (err.status === 404) {
      return "Le livre ou l'adhérent sélectionné n'existe plus.";
    }
    if (err.status === 409) {
      return err.error?.message || "Cette réservation n'est pas autorisée.";
    }
    return "Une erreur inattendue est survenue.";
  }
}