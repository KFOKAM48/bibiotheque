import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { CompteurReservations, Reservation, ReservationRequest, STATUTS_RESERVATION } from '../_model/reservation';
import { Users } from '../_model/users';
import { BooksService } from '../_service/books.service';
import { HttpErrorService } from '../_service/http-error.service';
import { ReservationService } from '../_service/reservation.service';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { ConfirmModalComponent } from '../confirm-modal/confirm-modal.component';
import { ReservationFormComponent } from '../reservation-form/reservation-form.component';

@Component({
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit {

  @ViewChild(ReservationFormComponent) reservationForm: ReservationFormComponent;
  @ViewChild(ConfirmModalComponent) modaleConfirmation: ConfirmModalComponent;

  reservations: Reservation[] = [];
  reservationsAffichees: Reservation[] = [];
  reservationAAnnuler: Reservation;
  messageConfirmation = '';

  /**
   * Tri sur la date d'expiration : '' (ordre de l'API), 'asc' ou 'desc'.
   */
  sensTri = '';
  readonly taillePage = 10;
  page = 1;
  nombrePages = 1;
  pages: number[] = [];
  books: Books[] = [];
  users: Users[] = [];
  compteurs: CompteurReservations[] = [];

  statuts = STATUTS_RESERVATION;
  statutFiltre = '';

  chargement = false;
  erreurChargement = '';
  erreurCreation = '';
  erreurAnnulation = '';

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
    private userAuthService: UserAuthService,
    private httpErrorService: HttpErrorService,
    private route: ActivatedRoute
  ) { }

  /**
   * La route 'reservations' (Admin) affiche les réservations de tous les adhérents,
   * la route 'mes-reservations' (User) uniquement celles de l'adhérent connecté.
   */
  estAdmin = ((this.route.snapshot.data['roles'] || []) as string[]).includes('Admin');
  adherentConnecteId = this.userAuthService.getUserId();
  adherentConnecteNom = this.userAuthService.getName();

  ngOnInit(): void {
    this.getReservations();
    this.getBooks();
    this.getCompteurs();
    if (this.estAdmin) {
      this.getUsers();
    }
  }

  getReservations() {
    this.chargement = true;
    this.erreurChargement = '';
    this.reservationService.getReservationsList(this.statutFiltre, this.estAdmin ? undefined : this.adherentConnecteId)
      .subscribe(data => {
        this.reservations = data;
        this.page = 1;
        this.majAffichage();
        this.chargement = false;
      },
      (error: HttpErrorResponse) => {
        this.reservations = [];
        this.majAffichage();
        this.erreurChargement = this.httpErrorService.getErrorMessage(error,
          "Les réservations demandées sont introuvables.");
        this.chargement = false;
      });
  }

  trierParExpiration() {
    this.sensTri = this.sensTri === 'asc' ? 'desc' : 'asc';
    this.page = 1;
    this.majAffichage();
  }

  allerALaPage(page: number) {
    if (page < 1 || page > this.nombrePages) {
      return;
    }
    this.page = page;
    this.majAffichage();
  }

  /**
   * Le tri porte sur l'ensemble des réservations chargées, la pagination ne
   * découpe que ce qui est affiché.
   */
  private majAffichage() {
    const liste = this.reservations.slice();
    if (this.sensTri) {
      liste.sort((premiere, seconde) => {
        const comparaison = (premiere.dateExpiration || '').localeCompare(seconde.dateExpiration || '');
        return this.sensTri === 'asc' ? comparaison : -comparaison;
      });
    }

    this.nombrePages = Math.max(1, Math.ceil(liste.length / this.taillePage));
    if (this.page > this.nombrePages) {
      this.page = this.nombrePages;
    }
    this.pages = Array.from({ length: this.nombrePages }, (valeur, index) => index + 1);

    const debut = (this.page - 1) * this.taillePage;
    this.reservationsAffichees = liste.slice(debut, debut + this.taillePage);
  }

  creerReservation(reservation: ReservationRequest) {
    this.erreurCreation = '';
    this.reservationService.createReservation(reservation).subscribe(data => {
      this.reservationForm.reinitialiser();
      this.getReservations();
      this.getCompteurs();
    },
    (error: HttpErrorResponse) => {
      this.erreurCreation = this.httpErrorService.getErrorMessage(error,
        "Le livre ou l'adhérent sélectionné n'existe pas.");
    });
  }

  annulerReservation(reservation: Reservation) {
    this.reservationAAnnuler = reservation;
    this.messageConfirmation =
      `Confirmez-vous l'annulation de la réservation du livre "${reservation.livreNom}" ?`;
    this.modaleConfirmation.ouvrir();
  }

  confirmerAnnulation() {
    this.erreurAnnulation = '';
    this.reservationService.cancelReservation(this.reservationAAnnuler.id).subscribe(data => {
      this.getReservations();
      this.getCompteurs();
    },
    (error: HttpErrorResponse) => {
      this.erreurAnnulation = this.httpErrorService.getErrorMessage(error,
        "Cette réservation n'existe pas.");
    });
  }

  private getBooks() {
    this.booksService.getBooksList().subscribe(data => {
      this.books = data;
    });
  }

  private getCompteurs() {
    this.reservationService.getCompteursReservationsActives().subscribe(data => {
      this.compteurs = data;
    });
  }

  private getUsers() {
    this.usersService.getUsersList().subscribe(data => {
      this.users = data;
    });
  }

}
