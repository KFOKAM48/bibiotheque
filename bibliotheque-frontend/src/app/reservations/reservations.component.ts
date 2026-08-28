import { Component, OnInit, OnDestroy } from '@angular/core';
import { Router } from '@angular/router';
import { Reservation } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit, OnDestroy {

  reservations: Reservation[] = [];

  loading = false;
  errorMessage = '';
  cancelError = '';
  private messageTimer: any;

  statutFilter = '';

  readonly STATUTS = [
    { value: '', label: 'Tous' },
    { value: 'EN_ATTENTE', label: 'En attente' },
    { value: 'DISPONIBLE', label: 'Disponible' },
    { value: 'ANNULEE', label: 'Annulée' },
    { value: 'EXPIREE', label: 'Expirée' },
    { value: 'HONOREE', label: 'Honorée' }
  ];

  isAdmin = false;
  userId: number;

  constructor(
    private reservationService: ReservationService,
    private usersService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router
  ) {
    this.userId = this.userAuthService.getUserId();
  }

  ngOnInit(): void {
    this.isAdmin = this.usersService.roleMatch(['Admin']);
    this.loadReservations();
  }

  ngOnDestroy(): void {
    if (this.messageTimer) clearTimeout(this.messageTimer);
  }

  private autoDismissCancelError(): void {
    if (this.messageTimer) clearTimeout(this.messageTimer);
    this.messageTimer = setTimeout(() => {
      this.cancelError = '';
    }, 5000);
  }

  loadReservations(): void {
    this.loading = true;
    this.errorMessage = '';

    let request$;
    if (this.isAdmin) {
      request$ = this.reservationService.getReservations(this.statutFilter || undefined);
    } else {
      request$ = this.reservationService.getReservationsByAdherent(this.userId, this.statutFilter || undefined);
    }

    request$.subscribe({
      next: (data) => {
        this.reservations = data;
        this.loading = false;
      },
      error: (error) => {
        this.loading = false;
        if (error.status === 0) {
          this.errorMessage = 'Le serveur est injoignable. Veuillez réessayer ultérieurement.';
        } else {
          this.errorMessage = error.error?.message || 'Une erreur est survenue lors du chargement des réservations.';
        }
      }
    });
  }

  goToCreate(): void {
    this.router.navigate(['/reservations/creer']);
  }

  onStatutFilterChange(statut: string): void {
    this.statutFilter = statut;
    this.loadReservations();
  }

  onReservationCancelled(id: number): void {
    this.cancelError = '';
    this.reservationService.cancelReservation(id).subscribe({
      next: () => this.loadReservations(),
      error: (error) => {
        if (error.status === 0) {
          this.cancelError = 'Le serveur est injoignable.';
        } else {
          this.cancelError = error.error?.message || 'Une erreur est survenue lors de l\'annulation.';
        }
        this.autoDismissCancelError();
      }
    });
  }
}
