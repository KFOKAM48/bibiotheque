import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { ReservationCreateDTO } from '../_model/reservation';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css'],
})
export class ReservationFormComponent {
  @Input() books: Books[] = [];
  @Input() adherents: Users[] = [];
  @Input() submitting = false;
  @Input() errorMessage: string | null = null;
  @Output() create = new EventEmitter<ReservationCreateDTO>();

  livreId: number | null = null;
  adherentId: number | null = null;

  get canSubmit(): boolean {
    return (
      this.livreId !== null && this.adherentId !== null && !this.submitting
    );
  }

  onSubmit(): void {
    if (!this.canSubmit) {
      return;
    }
    this.create.emit({ livreId: this.livreId!, adherentId: this.adherentId! });
  }
}
