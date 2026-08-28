import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { Books } from '../_model/books';
import { ReservationRequest } from '../_model/reservation';
import { Users } from '../_model/users';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  @Input() livres: Books[];
  @Input() adherents: Users[];
  /**
   * Un adhérent ne réserve que pour lui-même : la liste déroulante est alors remplacée
   * par son nom, en lecture seule.
   */
  @Input() adherentImpose: boolean;
  @Input() adherentImposeId: number;
  @Input() adherentImposeNom: string;
  @Input() erreur: string;
  @Output() creer = new EventEmitter<ReservationRequest>();

  reservation: ReservationRequest = new ReservationRequest();

  constructor() { }

  ngOnInit(): void {
    this.reinitialiser();
  }

  estValide(): boolean {
    return this.reservation.livreId != null && this.reservation.adherentId != null;
  }

  reinitialiser() {
    this.reservation = new ReservationRequest();
    if (this.adherentImpose) {
      this.reservation.adherentId = this.adherentImposeId;
    }
  }

  onSubmit() {
    this.creer.emit(this.reservation);
  }

}
