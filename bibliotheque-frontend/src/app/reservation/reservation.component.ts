
import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Reservation, ReservationCreate } from '../_model/reservation';
import { ReservationService } from '../_service/reservation.service';
import { Books } from '../_model/books';
import { BooksService } from '../_service/books.service';
import { Users } from '../_model/users';
import { UsersService } from '../_service/users.service';
 
type ListState = 'chargement' | 'donnees' | 'vide' | 'erreur';
 
@Component({
  selector: 'app-reservation',
  templateUrl: './reservation.component.html',
  styleUrls: ['./reservation.component.css']
})
export class ReservationComponent implements OnInit {
 
  // ---------- Liste ----------
  reservations: Reservation[] = [];
  listState: ListState = 'chargement';
  listErrorMessage = '';
 
  readonly statuts = ['EN_ATTENTE', 'DISPONIBLE', 'ANNULEE', 'EXPIREE', 'HONOREE'];
  readonly statutsActifs = ['EN_ATTENTE', 'DISPONIBLE'];
  statutFiltre = '';
 
  // ---------- Formulaire de creation ----------
  books: Books[] = [];
  users: Users[] = [];
  nouvelleReservation: ReservationCreate = new ReservationCreate();
  creationEnCours = false;
  creationErreur = '';
 
  // ---------- Annulation ----------
  annulationEnCoursId: number | null = null;
  annulationErreur = '';
 
  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
  ) { }
 
  ngOnInit(): void {
    this.chargerReservations();
    this.chargerListesDeroulantes();
  }
 
  // ================= Liste =================
 
  chargerReservations(): void {
    this.listState = 'chargement';
    this.listErrorMessage = '';
 
    const statut = this.statutFiltre ? this.statutFiltre : undefined;
 
    this.reservationService.getReservations(statut).subscribe({
      next: (data) => {
        this.reservations = data;
        this.listState = (data && data.length > 0) ? 'donnees' : 'vide';
      },
      error: (err: HttpErrorResponse) => {
        this.listState = 'erreur';
        this.listErrorMessage = this.messageErreur(
          err,
          "Impossible de récupérer les réservations. Réessayez."
        );
      }
    });
  }
 
  onFiltreChange(): void {
    this.chargerReservations();
  }
 
  // ================= Listes deroulantes du formulaire =================
 
  private chargerListesDeroulantes(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => this.books = data,
      error: () => this.books = []
    });
 
    this.usersService.getUsersList().subscribe({
      next: (data) => this.users = data,
      error: () => this.users = []
    });
  }
 
  // ================= Creation =================
 
  get formulaireValide(): boolean {
    return !!this.nouvelleReservation.livreId && !!this.nouvelleReservation.adherentId;
  }
 
  creerReservation(): void {
    if (!this.formulaireValide || this.creationEnCours) {
      return;
    }
 
    this.creationEnCours = true;
    this.creationErreur = '';
 
    this.reservationService.createReservation(this.nouvelleReservation).subscribe({
      next: () => {
        this.creationEnCours = false;
        this.nouvelleReservation = new ReservationCreate();
        this.chargerReservations();
      },
      error: (err: HttpErrorResponse) => {
        this.creationEnCours = false;
        this.creationErreur = this.messageErreur(
          err,
          "La création de la réservation a échoué. Réessayez."
        );
      }
    });
  }
 
  // ================= Annulation =================
 
  peutAnnuler(reservation: Reservation): boolean {
    return this.statutsActifs.includes(reservation.statut);
  }
 
  annuler(reservation: Reservation): void {
    const confirmee = window.confirm(
      `Confirmez-vous l'annulation de la réservation du livre "${reservation.livreNom}" ` +
      `pour ${reservation.adherentNom} ?`
    );
    if (!confirmee) {
      return;
    }
 
    this.annulationErreur = '';
    this.annulationEnCoursId = reservation.id;
 
    this.reservationService.cancelReservation(reservation.id).subscribe({
      next: (reservationMiseAJour) => {
        this.annulationEnCoursId = null;
        const index = this.reservations.findIndex(r => r.id === reservation.id);
        if (index !== -1) {
          this.reservations[index] = reservationMiseAJour;
        }
      },
      error: (err: HttpErrorResponse) => {
        this.annulationEnCoursId = null;
        this.annulationErreur = this.messageErreur(
          err,
          "L'annulation a échoué. Réessayez."
        );
      }
    });
  }
 
  // ================= Aide commune =================
 
  /**
   * Transforme une erreur HTTP en message lisible :
   * - status 0        -> le serveur est injoignable (backend arrete, reseau coupe...)
   * - err.error.message -> le message precis renvoye par le GlobalExceptionHandler
   *                        du backend (400, 404, 409)
   * - sinon           -> message de repli generique mais fourni par l'appelant
   */
  private messageErreur(err: HttpErrorResponse, messageParDefaut: string): string {
    if (err.status === 0) {
      return "Le serveur est injoignable. Vérifiez qu'il est démarré, puis réessayez.";
    }
    if (err.error && typeof err.error === 'object' && err.error.message) {
      return err.error.message;
    }
    return messageParDefaut;
  }
}
 
