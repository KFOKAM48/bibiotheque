import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { Reservation, STATUTS_ANNULABLES } from '../_model/reservation';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent implements OnInit {

  @Input() reservations: Reservation[];
  @Input() sensTri: string;
  @Output() trierParExpiration = new EventEmitter<void>();
  @Output() annuler = new EventEmitter<Reservation>();

  constructor() { }

  ngOnInit(): void {
  }

  estAnnulable(reservation: Reservation): boolean {
    return STATUTS_ANNULABLES.includes(reservation.statut);
  }

}
