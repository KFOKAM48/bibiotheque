import { Component, OnInit, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { messageErreur } from '../_service/http-error';

@Component({
  selector: 'app-reservation-list',
  templateUrl: './reservation-list.component.html',
  styleUrls: ['./reservation-list.component.css']
})
export class ReservationListComponent implements OnInit {

  @Output() annulationEffectuee = new EventEmitter<void>();

  reservations: Reservation[] = [];
  filteredReservations: Reservation[] = [];
  statutFilter: string = '';
  loading: boolean = true;
  error: string = '';

  statuts: string[] = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];

  // Affichage seul : les valeurs envoyées à l'API restent celles de statuts[].
  private readonly libelles: { [key: string]: string } = {
    'EN_ATTENTE': 'En attente',
    'DISPONIBLE': 'Disponible',
    'ANNULEE': 'Annulée',
    'EXPIREE': 'Expirée',
    'HONOREE': 'Honorée'
  };

  private readonly classes: { [key: string]: string } = {
    'EN_ATTENTE': 'statut--attente',
    'DISPONIBLE': 'statut--disponible',
    'ANNULEE': 'statut--annulee',
    'EXPIREE': 'statut--expiree',
    'HONOREE': 'statut--honoree'
  };

  constructor(private reservationService: ReservationService) { }

  ngOnInit(): void {
    this.loadReservations();
  }

  statutLibelle(statut: string): string {
    return this.libelles[statut] || statut;
  }

  statutClasse(statut: string): string {
    return this.classes[statut] || 'statut--annulee';
  }

  loadReservations(): void {
    this.loading = true;
    this.error = '';
    this.reservationService.getReservationsList().subscribe(
      (data) => {
        this.reservations = data;
        this.applyFilter();
        this.loading = false;
      },
      (err) => {
        this.error = messageErreur(err, 'Impossible de charger les réservations.');
        this.loading = false;
      }
    );
  }

  applyFilter(): void {
    if (this.statutFilter) {
      this.filteredReservations = this.reservations.filter(r => r.statut === this.statutFilter);
    } else {
      this.filteredReservations = [...this.reservations];
    }
  }

  onFilterChange(): void {
    this.applyFilter();
  }

  onAnnulationEffectuee(): void {
    this.loadReservations();
    this.annulationEffectuee.emit();
  }
}
