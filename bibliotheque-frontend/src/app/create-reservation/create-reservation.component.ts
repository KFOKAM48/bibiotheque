import { Component, Input, Output, EventEmitter, OnChanges, SimpleChanges } from '@angular/core';
import { ReservationRequest } from '../_model/reservation';
import { Books } from '../_model/books';
import { Users } from '../_model/users';

@Component({
  selector: 'app-create-reservation',
  templateUrl: './create-reservation.component.html',
  styleUrls: ['./create-reservation.component.css']
})
export class CreateReservationComponent implements OnChanges {

  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Input() creating: boolean = false;
  @Input() errorMessage: string = '';
  @Input() successMessage: string = '';
  @Output() reservationCreated = new EventEmitter<ReservationRequest>();

  reservation: ReservationRequest = new ReservationRequest();

  get isFormValid(): boolean {
    return !!(this.reservation.livreId && this.reservation.adherentId);
  }

  ngOnChanges(changes: SimpleChanges): void {
    // Reset form on success
    if (changes['successMessage'] && changes['successMessage'].currentValue) {
      this.reservation = new ReservationRequest();
    }
  }

  onSubmit(): void {
    if (!this.isFormValid) {
      return;
    }
    this.reservationCreated.emit(this.reservation);
  }
}
