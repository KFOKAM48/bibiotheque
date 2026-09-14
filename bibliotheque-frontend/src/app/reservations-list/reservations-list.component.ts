import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Books } from '../_model/books';
import { Reservation } from '../_model/reservation';
import { Users } from '../_model/users';
import { LanguageService } from '../_service/language.service';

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

  constructor(private language: LanguageService) {}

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

  statusLabel(status: string): string {
    const keys: { [key: string]: string } = {
      EN_ATTENTE: 'reservation.status.pending', DISPONIBLE: 'reservation.status.available',
      ANNULEE: 'reservation.status.cancelled', EXPIREE: 'reservation.status.expired', HONOREE: 'reservation.status.honoured'
    };
    return keys[status] ? this.language.translate(keys[status]) : status;
  }

  requestCancel(reservation: Reservation): void {
    this.cancel.emit(reservation);
  }
}
