import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { ReservationRequest } from '../_model/reservation-request';
import { Users } from '../_model/users';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-create-form',
  templateUrl: './reservation-create-form.component.html',
  styleUrls: ['./reservation-create-form.component.css']
})
export class ReservationCreateFormComponent {

  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Input() loading: boolean = false;
  @Input() errorMessage: string = '';

  @Output() reservationCreee = new EventEmitter<void>();
  @Output() erreurCreation = new EventEmitter<string>();

  livreId: number | null = null;
  adherentId: number | null = null;

  constructor(private reservationService: ReservationService) { }

  get formulaireValide(): boolean {
    return this.livreId !== null && this.adherentId !== null;
  }

  creerReservation(): void {
    if (!this.formulaireValide) {
      return;
    }

    this.loading = true;
    this.erreurCreation.emit('');

    const request: ReservationRequest = {
      livreId: this.livreId!,
      adherentId: this.adherentId!
    };

    this.reservationService.createReservation(request).subscribe({
      next: () => {
        this.loading = false;
        this.livreId = null;
        this.adherentId = null;
        this.reservationCreee.emit();
      },
      error: (err) => {
        this.loading = false;
        let message = '';

        if (err.status === 409) {
          // RG-01, RG-02 ou RG-03
          message = err.error?.message || 'Conflit : cette réservation ne peut pas être créée.';
        } else if (err.status === 400) {
          // Champ manquant
          message = err.error?.message || 'Données invalides : veuillez vérifier les champs.';
        } else if (err.status === 404) {
          // Livre ou adhérent introuvable
          message = err.error?.message || 'Livre ou adhérent introuvable.';
        } else if (err.status === 0) {
          // Serveur injoignable
          message = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
        } else {
          message = `[Erreur ${err.status}] ${err.error?.message || 'Une erreur inattendue est survenue.'}`;
        }

        this.erreurCreation.emit(message);
      }
    });
  }
}
