import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../../_model/books';
import { Users } from '../../_model/users';
import { ReservationRequest } from '../../_model/reservation';
import { ReservationService } from '../../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent {

  @Input() livres: Books[] = [];
  @Input() adherents: Users[] = [];

  @Output() created = new EventEmitter<void>();

  request: ReservationRequest = new ReservationRequest();
  errorMessage: string | null = null;
  submitting: boolean = false;

  constructor(private reservationService: ReservationService) { }

  get isFormValid(): boolean {
    return !!this.request.livreId && !!this.request.adherentId;
  }

  onSubmit() {
    if (!this.isFormValid) return;

    this.submitting = true;
    this.errorMessage = null;

    this.reservationService.create(this.request).subscribe({
      next: () => {
        this.submitting = false;
        this.request = new ReservationRequest();
        this.created.emit();
      },
      error: (err) => {
        this.submitting = false;
        if (err.status === 400) {
          this.errorMessage = err.error?.message || 'Données invalides.';
        } else if (err.status === 404) {
          this.errorMessage = err.error?.message || 'Ressource non trouvée.';
        } else if (err.status === 409) {
          this.errorMessage = err.error?.message || 'Conflit avec les règles métier.';
        } else if (err.status === 0) {
          this.errorMessage = 'Le serveur est inaccessible. Veuillez réessayer plus tard.';
        } else {
          this.errorMessage = 'Une erreur inattendue est survenue (code ' + err.status + ').';
        }
      }
    });
  }
}
