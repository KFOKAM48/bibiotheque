import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent {

  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Output() reservationCreated = new EventEmitter<void>();

  livreId: number | null = null;
  adherentId: number | null = null;
  errorMessage = '';

  constructor(private reservationService: ReservationService) { }

  get isFormValid(): boolean {
    return this.livreId !== null && this.adherentId !== null;
  }

  onSubmit(): void {
    if (!this.isFormValid) {
      return;
    }

    this.errorMessage = '';

    this.reservationService.createReservation(this.livreId!, this.adherentId!).subscribe({
      next: () => {
        this.livreId = null;
        this.adherentId = null;
        this.reservationCreated.emit();
      },
      error: (error) => {
        if (error.status === 0) {
          this.errorMessage = 'Le serveur est injoignable.';
        } else if (error.status === 404) {
          this.errorMessage = error.error?.message || 'L\'identifiant fourni ne correspond à aucune ressource.';
        } else if (error.status === 409 || error.status === 400) {
          this.errorMessage = error.error?.message || 'Une erreur est survenue.';
        } else {
          this.errorMessage = 'Une erreur inattendue est survenue.';
        }
      }
    });
  }
}
