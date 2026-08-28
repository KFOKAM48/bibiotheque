import { Component, OnInit, Output, EventEmitter } from '@angular/core';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';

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

  constructor(private reservationService: ReservationService) { }

  ngOnInit(): void {
    this.loadReservations();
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
        this.error = 'Impossible de charger les réservations. Vérifiez que le serveur est accessible.';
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
