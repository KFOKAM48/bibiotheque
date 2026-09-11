import { ChangeDetectorRef, Component, OnInit, ViewChild, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin, of } from 'rxjs';
import { Books } from '../_model/books';
import { FiltreStatut, Reservation, ReservationRequest } from '../_model/reservation';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';
import { ToastService } from '../_shared/toast/toast.service';
import { CreateReservationComponent } from '../create-reservation/create-reservation.component';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/**
 * Ecran de gestion des reservations : conteneur.
 *
 * <p>Seul composant du module a injecter des services. Il detient l'etat de
 * l'ecran, declenche les appels, traduit les erreurs et coordonne la liste et le
 * formulaire ; les deux composants enfants ne font qu'afficher et remonter des
 * intentions.
 *
 * <p>Les trois canaux d'erreur sont volontairement distincts. Un echec de
 * chargement remplace la liste ; un refus metier a la creation s'affiche sous le
 * formulaire, sans effacer le tableau ; un refus a l'annulation s'affiche
 * au-dessus de la liste, qui reste visible. Les confondre reviendrait a effacer
 * l'ecran a chaque 409, alors que ces refus sont le fonctionnement normal des
 * regles de gestion.
 */
@Component({
  standalone: false,
  selector: 'app-reservations',
  templateUrl: './reservations.component.html',
  styleUrls: ['./reservations.component.css']
})
export class ReservationsComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  @ViewChild(CreateReservationComponent) formulaire?: CreateReservationComponent;

  reservations: Reservation[] = [];
  livres: Books[] = [];
  adherents: Users[] = [];

  filtre: FiltreStatut = 'TOUS';

  chargement = false;
  referentielsEnChargement = false;
  envoiEnCours = false;
  annulationEnCours: number | null = null;

  erreurChargement: string | null = null;
  erreurCreation: string | null = null;
  erreurAction: string | null = null;
  erreurReferentiels: string | null = null;

  /**
   * Vrai pour un bibliothecaire (role Admin), faux pour un adherent (role User).
   *
   * <p>Calcule une fois au montage et non a chaque cycle de detection : c'est
   * une lecture de `localStorage`, et le role ne change pas en cours de session.
   *
   * <p>Ce drapeau ne fait qu'ajuster l'affichage. Il ne protege rien : la
   * securite tient aux 401/403 du backend, qui s'appliquent quoi que le
   * navigateur affiche ou envoie.
   */
  estBibliothecaire = false;

  constructor(
    private reservationService: ReservationService,
    private booksService: BooksService,
    private usersService: UsersService,
    private toasts: ToastService
  ) { }

  ngOnInit(): void {
    this.estBibliothecaire = this.usersService.roleMatch(['Admin']);
    this.chargerReferentiels();
    this.charger();
  }

  /**
   * Charge la liste, selon le filtre courant.
   *
   * <p>`chargement` repasse a false dans les deux branches. C'est le point le
   * plus sensible de l'ecran : l'oublier cote erreur laisserait l'indicateur
   * tourner indefiniment quand le backend est arrete — precisement le defaut que
   * l'epreuve teste.
   */
  charger(): void {
    this.chargement = true;
    this.erreurChargement = null;

    const statut = this.filtre === 'TOUS' ? undefined : this.filtre;

    this.reservationService.lister(statut).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: reservations => {
        this.reservations = reservations;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.reservations = [];
        this.erreurChargement = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  /**
   * Referentiels du formulaire : la liste des livres, et — pour un
   * bibliothecaire seulement — celle des adherents.
   *
   * <p><b>Pourquoi la distinction.</b> `GET /admin/users` est reserve au role
   * Admin. L'appeler pour un adherent lui vaudrait un 403, que l'intercepteur
   * traduirait par une redirection vers `/forbidden` : l'ecran des reservations
   * deviendrait inaccessible a ceux-la memes a qui il est destine. Un adherent
   * n'a de toute facon personne a choisir, puisqu'il ne peut reserver que pour
   * lui-meme.
   *
   * <p>Leur echec est signale a part et ne condamne pas la liste des
   * reservations, qui reste consultable meme si le formulaire ne l'est pas.
   */
  private chargerReferentiels(): void {
    this.erreurReferentiels = null;
    // Un seul drapeau pour les deux appels : ils partent ensemble, et le
    // formulaire n'est utilisable que lorsque les listes attendues sont la.
    this.referentielsEnChargement = true;

    forkJoin({
      livres: this.booksService.getBooksList(),
      // `of([])` plutot qu'une branche separee : la suite du traitement — succes
      // comme erreur — reste ecrite une seule fois.
      adherents: this.estBibliothecaire ? this.usersService.getUsersList() : of([]),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ livres, adherents }) => {
        this.livres = livres;
        this.adherents = adherents;
        this.referentielsEnChargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.livres = [];
        this.adherents = [];
        this.erreurReferentiels =
          `Les listes du formulaire n'ont pas pu être chargées : ${messageErreur(err)}`;
        this.referentielsEnChargement = false;
      }
    });
  }

  surChangementDeFiltre(filtre: FiltreStatut): void {
    this.filtre = filtre;
    this.charger();
  }

  /**
   * Creation : en cas de succes la liste est rechargee, sans rechargement de
   * page. Le stock des livres ayant pu changer, les referentiels sont relus
   * aussi.
   */
  surCreation(requete: ReservationRequest): void {
    this.envoiEnCours = true;
    this.erreurCreation = null;

    this.reservationService.creer(requete).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: reservation => {
        this.envoiEnCours = false;
        this.formulaire?.reinitialiser();
        this.toasts.succes('Réservation créée',
          `« ${reservation.livreNom} » est réservé pour ${reservation.adherentNom}.`);
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.envoiEnCours = false;
        this.erreurCreation = messageErreur(err);
      }
    });
  }

  /**
   * Annulation. La confirmation a deja ete demandee par le composant liste : ce
   * qui arrive ici est une intention confirmee.
   */
  surAnnulation(reservation: Reservation): void {
    this.annulationEnCours = reservation.reservationId;
    this.erreurAction = null;

    this.reservationService.annuler(reservation.reservationId).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: () => {
        this.annulationEnCours = null;
        this.toasts.succes('Réservation annulée',
          `La réservation de « ${reservation.livreNom} » est passée au statut Annulée.`);
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.annulationEnCours = null;
        this.erreurAction = messageErreur(err);
        // La reservation a pu changer d'etat dans le dos de l'utilisateur —
        // c'est justement ce que dit un 409 RG-06. On resynchronise pour que la
        // liste affiche l'etat reel plutot que celui d'avant le refus.
        this.charger();
      }
    });
  }

  reessayer(): void {
    this.chargerReferentiels();
    this.charger();
  }

  fermerErreurAction(): void {
    this.erreurAction = null;
  }
}
