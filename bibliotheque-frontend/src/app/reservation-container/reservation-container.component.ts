import { Component, OnInit } from '@angular/core';
import { ReservationService } from '../_service/reservation.service';
import { Reservation } from '../_model/reservation';

@Component({
  selector: 'app-reservation-container',
  templateUrl: './reservation-container.component.html',
  styleUrls: ['./reservation-container.component.css']
})
export class ReservationContainerComponent implements OnInit {

  reservations: Reservation[] = [];
  loading: boolean = true;
  error: string | null = null;
  selectedStatut: string = '';

  constructor(private reservationService: ReservationService) { }

  ngOnInit(): void {
    this.chargerReservations();
  }

  chargerReservations(): void {
    this.loading = true;
    this.error = null;

    this.reservationService.getReservations(this.selectedStatut || undefined).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        if (err.status === 0) {
          this.error = 'Impossible de contacter le serveur. Vérifiez que le backend est démarré.';
        } else {
          this.error = 'Erreur lors du chargement des réservations.';
        }
        console.error('Erreur chargement réservations:', err);
      }
    });
  }

  onStatutChange(statut: string): void {
    this.selectedStatut = statut;
    this.chargerReservations();
  }

  onReservationChange(): void {
    this.chargerReservations();
  }
}
