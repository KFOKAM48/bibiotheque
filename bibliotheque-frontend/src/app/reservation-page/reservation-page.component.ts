import { Component, OnInit } from '@angular/core';
import { Reservation, ReservationRequest } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { UserAuthService } from '../_service/user-auth.service';

@Component({
  selector: 'app-reservation-page',
  templateUrl: './reservation-page.component.html',
  styleUrls: ['./reservation-page.component.css']
})
export class ReservationPageComponent implements OnInit {

  reservations: Reservation[] = [];
  loading = false;
  error: string | null = null;
  currentFilter = 'TOUS';
  formError: string | null = null;
  formSuccess = false;
  isAdmin = false;
  showDataset = false;

  constructor(
    private reservationService: ReservationService,
    private userAuthService: UserAuthService
  ) { }

  ngOnInit(): void {
    const roles = this.userAuthService.getRoles();
    this.isAdmin = roles && roles.some((r: any) => r.roleName === 'Admin');
    this.loadReservations();
  }

  loadReservations(): void {
    this.loading = true;
    this.error = null;

    const statut = this.currentFilter === 'TOUS' ? undefined : this.currentFilter;

    this.reservationService.getReservations(statut).subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (err) => {
        this.error = err.message || 'Impossible de contacter le serveur.';
        this.loading = false;
      }
    });
  }

  onFilterChange(statut: string): void {
    this.currentFilter = statut;
    this.loadReservations();
  }

  onSubmitForm(request: ReservationRequest): void {
    this.formError = null;
    this.formSuccess = false;

    this.reservationService.createReservation(request).subscribe({
      next: () => {
        this.formSuccess = true;
        this.formError = null;
        this.loadReservations();
        setTimeout(() => this.formSuccess = false, 3000);
      },
      error: (err) => {
        this.formError = err.message || 'Erreur lors de la création.';
        this.formSuccess = false;
      }
    });
  }

  onCancelReservation(id: number): void {
    this.reservationService.cancelReservation(id).subscribe({
      next: () => this.loadReservations(),
      error: (err) => {
        alert(err.message || 'Erreur lors de l\'annulation.');
      }
    });
  }

  onRetry(): void {
    this.loadReservations();
  }
}
