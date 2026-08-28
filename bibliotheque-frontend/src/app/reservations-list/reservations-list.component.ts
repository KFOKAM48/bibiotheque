import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { Reservation } from '../_model/reservation';
import { Users } from '../_model/users';

@Component({
  selector: 'app-reservations-list',
  templateUrl: './reservations-list.component.html',
  styleUrls: ['./reservations-list.component.css']
})
export class ReservationsListComponent {
  @Input() reservations: Reservation[] = [];
  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Input() cancellingId: number | null = null;
  @Output() cancel = new EventEmitter<Reservation>();

  bookTitle(id: number): string {
    const book = this.books.find(item => item.bookId === id);
    return book ? book.bookName : `Livre #${id}`;
  }

  memberName(id: number): string {
    const user = this.users.find(item => item.userId === id);
    return user ? (user.name || user.username) : `Adhérent #${id}`;
  }

  canCancel(reservation: Reservation): boolean {
    return reservation.statut === 'EN_ATTENTE' || reservation.statut === 'DISPONIBLE';
  }

  requestCancel(reservation: Reservation): void {
    this.cancel.emit(reservation);
  }
}
