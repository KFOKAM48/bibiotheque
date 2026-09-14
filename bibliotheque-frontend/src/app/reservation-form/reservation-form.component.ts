import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { ReservationCreateRequest } from '../_model/reservation';
import { Users } from '../_model/users';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent {
  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Input() submitting = false;
  @Input() errorMessage = '';
  @Output() create = new EventEmitter<ReservationCreateRequest>();

  form: { livreId: number | null; adherentId: number | null } = { livreId: null, adherentId: null };

  submit(): void {
    if (this.form.livreId !== null && this.form.adherentId !== null) {
      this.create.emit({ livreId: this.form.livreId, adherentId: this.form.adherentId });
    }
  }

  reset(): void {
    this.form = { livreId: null, adherentId: null };
  }
}
