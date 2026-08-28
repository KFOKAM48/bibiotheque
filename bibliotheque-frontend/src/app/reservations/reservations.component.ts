import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Books } from '../_model/books';
import { Reservation, ReservationRequest, STATUTS_RESERVATION } from '../_model/reservation';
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
  reservationAAnnuler: Reservation;
  messageConfirmation = '';
  books: Books[] = [];
  users: Users[] = [];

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
        this.chargement = false;
      },
      (error: HttpErrorResponse) => {
        this.reservations = [];
        this.erreurChargement = this.httpErrorService.getErrorMessage(error,
          "Les réservations demandées sont introuvables.");
        this.chargement = false;
      });
  }

  creerReservation(reservation: ReservationRequest) {
    this.erreurCreation = '';
    this.reservationService.createReservation(reservation).subscribe(data => {
      this.reservationForm.reinitialiser();
      this.getReservations();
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

  private getUsers() {
    this.usersService.getUsersList().subscribe(data => {
      this.users = data;
    });
  }

}
