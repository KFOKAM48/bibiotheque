import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { ReservationInput } from '../_model/reservation-input';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  books: Books[] = [];
  users: Users[] = [];
  reservationInput: ReservationInput = new ReservationInput();

  // États
  isLoading: boolean = false;
  isSubmitting: boolean = false;
  errorMessage: string = '';
  successMessage: string = '';

  constructor(
    private reservationService: ReservationService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.loadBooks();
    this.loadUsers();
  }

  /**
   * Charger la liste des livres.
   */
  loadBooks(): void {
    this.reservationService.getBooks().subscribe({
      next: (data) => {
        this.books = data;
      },
      error: (error) => {
        console.error('Erreur chargement livres:', error);
      }
    });
  }

  /**
   * Charger la liste des utilisateurs (adhérents).
   */
  loadUsers(): void {
    this.reservationService.getUsers().subscribe({
      next: (data) => {
        this.users = data;
      },
      error: (error) => {
        console.error('Erreur chargement utilisateurs:', error);
      }
    });
  }

  /**
   * Vérifier si le formulaire est valide.
   */
  isFormValid(): boolean {
    return this.reservationInput.livreId != null &&
           this.reservationInput.adherentId != null;
  }

  /**
   * Soumettre le formulaire de réservation.
   */
  onSubmit(): void {
    if (!this.isFormValid()) {
      return;
    }

    this.isSubmitting = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.reservationService.createReservation(this.reservationInput).subscribe({
      next: (response) => {
        this.successMessage = 'Réservation créée avec succès !';
        this.isSubmitting = false;
        // Réinitialiser le formulaire
        this.reservationInput = new ReservationInput();
        // Rediriger vers la liste après 1.5s
        setTimeout(() => {
          this.router.navigate(['/reservations']);
        }, 1500);
      },
      error: (error) => {
        this.isSubmitting = false;
        this.handleError(error);
      }
    });
  }

  /**
   * Gérer les erreurs de l'API.
   */
  private handleError(error: any): void {
    if (error.status === 0) {
      this.errorMessage = 'Le serveur est injoignable. Vérifiez que le backend est démarré.';
    } else if (error.status === 400) {
      // Erreur de validation
      this.errorMessage = error.error?.erreur || error.error?.message || 'Champ manquant ou invalide';
    } else if (error.status === 404) {
      this.errorMessage = 'Livre ou adhérent introuvable';
    } else if (error.status === 409) {
      // Conflit métier (règles de gestion)
      this.errorMessage = error.error?.erreur || error.error?.message || 'Conflit : vérifiez les règles de gestion';
    } else {
      this.errorMessage = `Erreur ${error.status} : ${error.error?.erreur || error.error?.message || 'Une erreur est survenue'}`;
    }
  }
}
