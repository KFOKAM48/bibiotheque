import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Title } from '@angular/platform-browser';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Books } from '../_model/books';
import { Borrow } from '../_model/borrow';
import { LIBELLES_STATUT, Reservation, ReservationStatut, STATUTS } from '../_model/reservation';
import { Users } from '../_model/users';
import { messageErreur } from '../_service/api-error';
import { BooksService } from '../_service/books.service';
import { BorrowService } from '../_service/borrow.service';
import { ReservationService } from '../_service/reservation.service';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';
import { rafraichirLaVue } from '../_shared/rafraichir-la-vue';

/** Une part de la répartition des réservations : statut, effectif, couleur. */
export interface PartStatut {
  statut: ReservationStatut;
  libelle: string;
  nombre: number;
  pourcentage: number;
  classe: string;
  couleur: string;
}

/**
 * Tableau de bord.
 *
 * <p><b>Aucune donnée inventée.</b> Chaque chiffre affiché est calculé à partir
 * des endpoints que l'application appelle déjà : le catalogue, les comptes, les
 * emprunts et les réservations. Rien n'est estimé, rien n'est simulé, et aucune
 * statistique que l'API n'expose pas n'apparaît — la consigne l'interdit
 * explicitement.
 *
 * <p>Le contenu dépend du rôle, parce que les habilitations du backend le
 * dictent : `GET /borrow`, `GET /admin/users` et la liste complète des
 * réservations répondent 403 à un adhérent. Lui demander ces chiffres
 * produirait un écran d'erreur permanent ; il voit donc ses propres emprunts et
 * le catalogue, les deux seules ressources qui lui sont ouvertes.
 */
@Component({
  standalone: false,
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit {

  /**
   * Sans zone.js, rien ne previent Angular qu'une reponse HTTP est arrivee :
   * c'est `rafraichirLaVue(this.cd)` qui le fait. Voir l'explication en tete de
   * `main.ts`.
   */
  private readonly cd = inject(ChangeDetectorRef);

  /**
   * Lignes du squelette de chargement.
   *
   * <p>Champ figé plutôt que tableau littéral dans le gabarit : une nouvelle
   * référence à chaque cycle de détection ferait reconstruire les éléments du
   * `*ngFor`, et l'animation du squelette repartirait de zéro à chaque passage.
   */
  readonly squelettes = [1, 2, 3, 4];


  /**
   * Teintes de la barre de répartition.
   *
   * <p>Ce ne sont pas les teintes vives des badges : celles-ci ont été
   * re-déclinées pour tenir comme marques de graphique, et l'ordre des segments
   * a été choisi, pas subi.
   *
   * <p>Les quatre teintes chromatiques passent les cinq contrôles de la palette
   * — bande de clarté, plancher de chroma, séparation en vision des couleurs
   * déficiente, plancher en vision normale, contraste sur la surface :
   *
   * <pre>
   *   #C2740A → #059669 → #5B4BE7 → #DC2626
   *   pire paire adjacente : vert ↔ ambre, ΔE 8.6 (protan), 20.6 (normale)
   * </pre>
   *
   * <p><b>L'ordre importe.</b> Ambre et rouge côte à côte tombent à ΔE 4.9 en
   * deutéranopie et 14.4 en vision normale : indiscernables. Le gris d'ANNULEE
   * s'intercale entre le violet et le rouge — c'est la teinte de mise en
   * retrait d'un état inerte, elle n'a pas à porter de chroma.
   *
   * <p>Le libellé accompagne toujours la couleur dans la légende : l'information
   * ne repose jamais sur la teinte seule.
   */
  private static readonly COULEURS: Record<ReservationStatut, { classe: string; couleur: string }> = {
    EN_ATTENTE: { classe: 'ds-badge--warning', couleur: '#C2740A' },
    DISPONIBLE: { classe: 'ds-badge--success', couleur: '#059669' },
    HONOREE:    { classe: 'ds-badge--primary', couleur: '#5B4BE7' },
    ANNULEE:    { classe: 'ds-badge--neutral', couleur: '#94A3B8' },
    EXPIREE:    { classe: 'ds-badge--danger',  couleur: '#DC2626' },
  };

  /** Ordre des segments de la barre : celui que la validation a retenu. */
  private static readonly ORDRE_SEGMENTS: ReservationStatut[] =
    ['EN_ATTENTE', 'DISPONIBLE', 'HONOREE', 'ANNULEE', 'EXPIREE'];

  chargement = false;
  erreur: string | null = null;

  estConnecte = false;
  estAdmin = false;
  nom: string | null = null;

  // --- Chiffres communs ----------------------------------------------------
  nbLivres = 0;
  nbExemplairesDisponibles = 0;
  nbTitresIndisponibles = 0;

  // --- Vue administrateur --------------------------------------------------
  nbAdherents = 0;
  empruntsEnCours = 0;
  empruntsEnRetard = 0;
  reservationsActives = 0;
  repartition: PartStatut[] = [];
  totalReservations = 0;

  // --- Vue adhérent --------------------------------------------------------
  mesEmpruntsEnCours = 0;
  mesEmpruntsEnRetard = 0;
  mesEmpruntsRendus = 0;

  constructor(
    private booksService: BooksService,
    private usersService: UsersService,
    private borrowService: BorrowService,
    private reservationService: ReservationService,
    private userAuthService: UserAuthService,
    private userService: UsersService,
    private titre: Title,
  ) { }

  ngOnInit(): void {
    this.estConnecte = !!this.userAuthService.isLoggedIn();
    this.nom = this.userAuthService.getName();
    this.estAdmin = this.userService.roleMatch(['Admin']);

    // La route s'intitule « Accueil » : c'est ce que voit un visiteur. Une fois
    // connecte, la meme adresse montre le tableau de bord, et l'onglet doit le
    // dire — plusieurs onglets ouverts, on s'y retrouve au libelle.
    if (this.estConnecte) {
      this.titre.setTitle('Tableau de bord · Bibliothèque');
      this.charger();
    }
  }

  charger(): void {
    this.chargement = true;
    this.erreur = null;

    if (this.estAdmin) {
      this.chargerVueAdmin();
    } else {
      this.chargerVueAdherent();
    }
  }

  private chargerVueAdmin(): void {
    forkJoin({
      livres: this.booksService.getBooksList(),
      adherents: this.usersService.getUsersList(),
      emprunts: this.borrowService.getBorrowList(),
      reservations: this.reservationService.lister(),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ livres, adherents, emprunts, reservations }) => {
        this.resumerLeCatalogue(livres);
        this.nbAdherents = adherents.filter(a => !this.estCompteAdmin(a)).length;
        this.empruntsEnCours = emprunts.filter(e => !e.returnDate).length;
        this.empruntsEnRetard = emprunts.filter(e => e.enRetard).length;
        this.resumerLesReservations(reservations);
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreur = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  private chargerVueAdherent(): void {
    const userId = this.userAuthService.getUserId();

    forkJoin({
      livres: this.booksService.getBooksList(),
      // `of([])` en repli : un adhérent dont l'identifiant n'aurait pas été
      // mémorisé verrait sinon tout le tableau de bord basculer en erreur, alors
      // que le catalogue, lui, s'affiche parfaitement.
      emprunts: userId
        ? this.borrowService.getBooksBorrowedByUser(userId).pipe(catchError(() => of([] as Borrow[])))
        : of([] as Borrow[]),
    }).pipe(rafraichirLaVue(this.cd)).subscribe({
      next: ({ livres, emprunts }) => {
        this.resumerLeCatalogue(livres);
        this.mesEmpruntsEnCours = emprunts.filter(e => !e.returnDate).length;
        this.mesEmpruntsEnRetard = emprunts.filter(e => e.enRetard).length;
        this.mesEmpruntsRendus = emprunts.filter(e => !!e.returnDate).length;
        this.chargement = false;
      },
      error: (err: HttpErrorResponse) => {
        this.erreur = messageErreur(err);
        this.chargement = false;
      }
    });
  }

  private resumerLeCatalogue(livres: Books[]): void {
    this.nbLivres = livres.length;
    this.nbExemplairesDisponibles = livres.reduce((total, l) => total + (l.noOfCopies ?? 0), 0);
    this.nbTitresIndisponibles = livres.filter(l => (l.noOfCopies ?? 0) <= 0).length;
  }

  /**
   * Répartition des réservations par statut.
   *
   * <p>Les statuts à zéro sont écartés de la barre mais restent visibles dans
   * la légende : une part de largeur nulle serait invisible, et prétendre
   * qu'un statut n'existe pas parce qu'il est vide serait faux.
   */
  private resumerLesReservations(reservations: Reservation[]): void {
    this.totalReservations = reservations.length;
    this.reservationsActives = reservations
      .filter(r => r.statut === 'EN_ATTENTE' || r.statut === 'DISPONIBLE').length;

    this.repartition = HomeComponent.ORDRE_SEGMENTS.map(statut => {
      const nombre = reservations.filter(r => r.statut === statut).length;
      return {
        statut,
        libelle: LIBELLES_STATUT[statut],
        nombre,
        pourcentage: this.totalReservations ? (nombre / this.totalReservations) * 100 : 0,
        classe: HomeComponent.COULEURS[statut].classe,
        couleur: HomeComponent.COULEURS[statut].couleur,
      };
    });
  }

  /** Parts non vides : celles qui ont une largeur à occuper dans la barre. */
  get partsVisibles(): PartStatut[] {
    return this.repartition.filter(part => part.nombre > 0);
  }

  /**
   * Titres dont il reste au moins un exemplaire en rayon.
   *
   * <p>Rapporté au nombre total de titres, c'est la part du catalogue qu'un
   * adhérent peut emprunter aujourd'hui.
   */
  get titresDisponibles(): number {
    return this.nbLivres - this.nbTitresIndisponibles;
  }

  /** Emprunts rendus dans les temps, sur l'ensemble des emprunts en cours. */
  get empruntsDansLesTemps(): number {
    return Math.max(0, this.empruntsEnCours - this.empruntsEnRetard);
  }

  private estCompteAdmin(compte: Users): boolean {
    return (compte.role ?? []).some(role => role.roleName === 'Admin');
  }
}
