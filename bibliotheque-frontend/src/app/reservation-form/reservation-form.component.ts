import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { ReservationRequest } from '../_model/reservation';
import { Users } from '../_model/users';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent {

  @Input() books: Books[] = [];
  @Input() adherents: Users[] = [];
  @Input() errorMessage = '';
  @Output() submitted = new EventEmitter<ReservationRequest>();

  selectedBookId: number | null = null;
  selectedAdherentId: number | null = null;

  submit(): void {
    if (this.selectedBookId !== null && this.selectedAdherentId !== null) {
      this.submitted.emit({
        livreId: this.selectedBookId,
        adherentId: this.selectedAdherentId
      });
    }
  }
}
