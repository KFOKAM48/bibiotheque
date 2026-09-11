import { Component, OnInit, Output, EventEmitter } from '@angular/core';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { ReservationService } from '../_service/reservation.service';
import { ReservationRequest } from '../_model/reservation-request';

@Component({
  selector: 'app-reservation-form',
  templateUrl: './reservation-form.component.html',
  styleUrls: ['./reservation-form.component.css']
})
export class ReservationFormComponent implements OnInit {

  livres: any[] = [];
  utilisateurs: any[] = [];

  selectedLivreId: number | null = null;
  selectedAdherentId: number | null = null;

  loading: boolean = false;
  erreurMessage: string | null = null;
  succesMessage: string | null = null;

  @Output() reservationCreee = new EventEmitter<void>();

  constructor(
    private booksService: BooksService,
    private usersService: UsersService,
    private reservationService: ReservationService
  ) { }

  ngOnInit(): void {
    this.chargerLivres();
    this.chargerUtilisateurs();
  }

  chargerLivres(): void {
    this.booksService.getBooksList().subscribe({
      next: (data) => {
        this.livres = data;
      },
      error: (err) => {
        console.error('Erreur chargement livres:', err);
      }
    });
  }

  chargerUtilisateurs(): void {
    this.usersService.getUsersList().subscribe({
      next: (data) => {
        this.utilisateurs = data;
      },
      error: (err) => {
        console.error('Erreur chargement utilisateurs:', err);
      }
    });
  }

  estValide(): boolean {
    return this.selectedLivreId !== null && this.selectedAdherentId !== null;
  }

  // Afficher une pop-up d'erreur
  afficherPopUpErreur(message: string): void {
    alert(`❌ Erreur\n\n${message}`);
  }

  // Afficher une pop-up de succès
  afficherPopUpSucces(message: string): void {
    alert(`✅ Succès\n\n${message}`);
  }

  creerReservation(): void {
    if (!this.estValide()) {
      this.afficherPopUpErreur('Veuillez sélectionner un livre et un adhérent.');
      return;
    }

    this.loading = true;
    this.erreurMessage = null;
    this.succesMessage = null;

    const reservation: ReservationRequest = {
      livreId: this.selectedLivreId!,
      adherentId: this.selectedAdherentId!
    };

    this.reservationService.creerReservation(reservation).subscribe({
      next: () => {
        this.loading = false;
        this.succesMessage = '✅ Réservation créée avec succès !';
        this.afficherPopUpSucces('Réservation créée avec succès !');

        this.selectedLivreId = null;
        this.selectedAdherentId = null;
        this.reservationCreee.emit();

        setTimeout(() => {
          this.succesMessage = null;
        }, 5000);
      },
      error: (err) => {
        this.loading = false;

        // GESTION DES ERREURS
        if (err.status === 400) {
          const message = err.error?.message || 'Données invalides. Vérifiez votre saisie.';
          this.afficherPopUpErreur(message);
        } else if (err.status === 404) {
          this.afficherPopUpErreur('Livre ou adhérent non trouvé. Veuillez sélectionner des valeurs existantes.');
        } else if (err.status === 409) {
          // Règle métier violée (RG-01, RG-02, RG-03)
          const message = err.error || 'Règle de gestion violée.';

          let titre = '';
          if (message.includes('RG-01')) {
            titre = '📖 Règle RG-01 : Livre disponible';
          } else if (message.includes('RG-02')) {
            titre = '📖 Règle RG-02 : Réservation déjà existante';
          } else if (message.includes('RG-03')) {
            titre = '📖 Règle RG-03 : Quota de 3 réservations atteint';
          } else {
            titre = '📖 Règle de gestion';
          }

          this.afficherPopUpErreur(`${titre}\n\n${message}`);
        } else if (err.status === 500) {
          let message = 'Erreur interne du serveur.\n\n';
          if (err.error?.message && err.error.message.includes('ConstraintViolationException')) {
            message += 'Ce livre est référencé dans des emprunts ou des réservations.\n';
            message += 'Vous ne pouvez pas le supprimer tant qu\'il est utilisé.\n\n';
            message += '💡 Supprimez d\'abord les emprunts ou réservations associés.';
          } else {
            message += 'Veuillez réessayer plus tard.';
          }
          this.afficherPopUpErreur(message);
        } else {
          this.afficherPopUpErreur('Une erreur est survenue. Veuillez réessayer.');
        }

        this.erreurMessage = err.error?.message || 'Erreur';
        console.error('Erreur création réservation:', err);
      }
    });
  }

  reinitialiser(): void {
    this.selectedLivreId = null;
    this.selectedAdherentId = null;
    this.erreurMessage = null;
    this.succesMessage = null;
  }
}
