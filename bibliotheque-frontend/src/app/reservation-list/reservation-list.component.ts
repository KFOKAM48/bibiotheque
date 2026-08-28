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

  classeBadge(statut: string): string {
    switch (statut) {
      case 'EN_ATTENTE':
        return 'bg-warning text-dark';
      case 'DISPONIBLE':
        return 'bg-success';
      case 'ANNULEE':
        return 'bg-secondary';
      case 'EXPIREE':
        return 'bg-danger';
      case 'HONOREE':
        return 'bg-primary';
      default:
        return 'bg-light text-dark';
    }
  }

}
