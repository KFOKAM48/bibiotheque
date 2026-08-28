import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { Reservation } from '../_model/reservation';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { ReservationService } from '../_service/reservation.service';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  // Émis vers le conteneur après une création réussie, pour rafraîchir la liste.
  @Output() created = new EventEmitter<Reservation>();

  books: Books[] = [];
  adherents: Users[] = [];

  selectedLivreId: number | null = null;
  selectedAdherentId: number | null = null;

  submitting = false;
  errorMessage: string | null = null;

  constructor(
    private booksService: BooksService,
    private usersService: UsersService,
    private reservationService: ReservationService
  ) { }

  ngOnInit(): void {
    this.booksService.getBooksList().subscribe(data => this.books = data);

    
  // Tous les utilisateurs peuvent être adhérents ici (les données existantes
  // montrent des réservations passées par des comptes Admin également).
    this.usersService.getUsersList().subscribe(data => 
      this.adherents = data);
  }

  get canSubmit(): boolean {
    return !!this.selectedLivreId && !!this.selectedAdherentId && !this.submitting;
  }

  submit(): void {
    if (!this.canSubmit) return;

    this.submitting = true;
    this.errorMessage = null;

    this.reservationService.createReservation({
      livreId: this.selectedLivreId!,
      adherentId: this.selectedAdherentId!
    }).subscribe({
      next: (reservation) => {
        this.submitting = false;
        this.selectedLivreId = null;
        this.selectedAdherentId = null;
        this.created.emit(reservation);
      },
      error: (err: HttpErrorResponse) => {
        this.submitting = false;
        this.errorMessage = err.error?.message
          ?? "Une erreur est survenue lors de la création de la réservation.";
      }
    });
  }
}
