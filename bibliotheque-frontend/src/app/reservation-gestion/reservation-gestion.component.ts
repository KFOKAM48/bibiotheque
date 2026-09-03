import { Component, OnInit } from '@angular/core';
import { ReservationService } from '../_service/reservation.service';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-reservation-gestion',
  templateUrl: './reservation-gestion.component.html',
  styleUrls: ['./reservation-gestion.component.css'],
})
export class ReservationGestionComponent implements OnInit {
  reservations: any[] = [];
  livres: any[] = [];
  adherents: any[] = [];
  enChargement: boolean = false;
  erreur: string = '';
  statutSelectionne: string = 'TOUS';

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
  ) {}

  ngOnInit(): void {
    this.chargerLivres();
    this.chargerAdherents();
    this.chargerReservations();
  }

  chargerLivres(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.livres = data;
      },
      error: (err) => {
        console.error('Erreur chargement livres', err);
      },
    });
  }

  chargerAdherents(): void {
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.adherents = data;
      },
      error: (err) => {
        console.error('Erreur chargement adherents', err);
      },
    });
  }

  chargerReservations(): void {
    this.enChargement = true;
    this.erreur = '';

    this.reservationService.getReservationsList().subscribe({
      next: (data) => {
        this.reservations = data;
        this.enChargement = false;
      },
      error: (err) => {
        this.erreur =
          'Le serveur est injoignable. Vérifiez votre connexion et réessayez.';
        this.enChargement = false;
      },
    });
  }

  get reservationsFiltrees(): any[] {
    if (this.statutSelectionne === 'TOUS') {
      return this.reservations;
    }
    return this.reservations.filter((r) => r.statut === this.statutSelectionne);
  }

  nomDuLivre(livreId: number): string {
    const livre = this.livres.find((l) => l.bookId === livreId);
    return livre ? livre.bookName : 'Livre inconnu';
  }

  nomDeLAdherent(adherentId: number): string {
    const adherent = this.adherents.find((a) => a.userId === adherentId);
    return adherent ? adherent.name : 'Adhérent inconnu';
  }

  messageErreurAnnulation: string = '';

  annulerReservation(reservation: any): void {
    const confirmation = window.confirm(
      `Voulez-vous vraiment annuler la réservation du livre "${this.nomDuLivre(reservation.livreId)}" ?`,
    );

    if (!confirmation) {
      return;
    }

    this.messageErreurAnnulation = '';

    this.reservationService.annulerReservation(reservation.id).subscribe({
      next: (data) => {
        reservation.statut = data.statut;
      },
      error: (err) => {
        this.messageErreurAnnulation =
          err.error?.message || "Impossible d'annuler cette réservation.";
      },
    });
  }

  peutEtreAnnulee(statut: string): boolean {
    return statut === 'EN_ATTENTE' || statut === 'DISPONIBLE';
  }
}
