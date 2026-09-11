import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';

import { ReservationsComponent } from './reservations.component';
import { CreateReservationComponent } from '../create-reservation/create-reservation.component';
import { ReservationsListComponent } from '../reservations-list/reservations-list.component';
import { UserAuthService } from '../_service/user-auth.service';
import { environment } from '../../environments/environment';
import { monterLeComposant } from '../_testing/socle-de-test';

/**
 * Tests de l'ecran des reservations.
 *
 * <p>L'ecran etait reserve au bibliothecaire. Il est desormais ouvert aux deux
 * roles, et c'est ce que ces tests verrouillent : il ne doit pas appeler la
 * meme chose selon qui le consulte.
 *
 * <p>Le piege est precis. `GET /admin/users` repond 403 a un adherent ;
 * l'intercepteur traduirait ce 403 par une redirection vers `/forbidden`, et
 * l'ecran se refermerait au montage sur ceux-la memes a qui il est destine.
 */
describe('ReservationsComponent', () => {

  let composant: ReservationsComponent;
  let fixture: ComponentFixture<ReservationsComponent>;
  let backend: HttpTestingController;
  let auth: UserAuthService;

  const RESERVATIONS = `${environment.apiUrl}/api/reservations`;
  const LIVRES = `${environment.apiUrl}/admin/books`;
  const ADHERENTS = `${environment.apiUrl}/admin/users`;

  beforeEach(async () => {
    await monterLeComposant(
      ReservationsComponent, CreateReservationComponent, ReservationsListComponent);

    fixture = TestBed.createComponent(ReservationsComponent);
    composant = fixture.componentInstance;
    backend = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(UserAuthService);

    localStorage.clear();
  });

  afterEach(() => localStorage.clear());

  /** Place en session un utilisateur connecte portant le role indique. */
  function connecter(roleName: string): void {
    auth.setToken('jeton-de-test');
    auth.setRoles([{ roleName }] as unknown as []);
  }

  describe('Adherent (role User)', () => {

    beforeEach(() => {
      connecter('User');
      fixture.detectChanges(); // declenche ngOnInit
    });

    /** Le test central de cet ecran. */
    it("n'appelle jamais GET /admin/users, qui lui repondrait 403", () => {
      // `match` renvoie les requetes emises : on affirme sur ce qui est parti,
      // plutot que sur l'absence d'echec d'un `expectNone` — qui ne compte pas
      // comme une assertion pour Jasmine et laisserait le test vide.
      expect(backend.match(ADHERENTS).length)
        .withContext('aucune requete ne doit viser la liste des adherents')
        .toBe(0);

      expect(backend.match(LIVRES).length).toBe(1);
      expect(backend.match(r => r.url === RESERVATIONS).length).toBe(1);
    });

    it('charge malgre tout le catalogue et ses propres reservations', () => {
      backend.expectOne(LIVRES).flush([{ bookId: 1, bookName: 'L2', noOfCopies: 0 }]);
      backend.expectOne(r => r.url === RESERVATIONS).flush([
        { reservationId: 9, livreId: 1, adherentId: 4, statut: 'EN_ATTENTE' },
      ]);

      expect(composant.livres.length).toBe(1);
      expect(composant.reservations.length).toBe(1);
      expect(composant.adherents).toEqual([]);
      expect(composant.referentielsEnChargement).toBeFalse();
      backend.verify();
    });

    it('se sait adherent et le transmet au formulaire', () => {
      backend.expectOne(LIVRES).flush([]);
      backend.expectOne(r => r.url === RESERVATIONS).flush([]);

      expect(composant.estBibliothecaire).toBeFalse();

      fixture.detectChanges();

      // Le conteneur garde une reference sur le formulaire (@ViewChild) : c'est
      // l'instance reellement liee au gabarit, donc celle dont l'entree a ete
      // alimentee par le binding.
      expect(composant.formulaire?.estBibliothecaire).toBeFalse();
      backend.verify();
    });
  });

  describe('Bibliothecaire (role Admin)', () => {

    beforeEach(() => {
      connecter('Admin');
      fixture.detectChanges();
    });

    it('charge la liste des adherents pour alimenter le formulaire', () => {
      backend.expectOne(LIVRES).flush([]);
      backend.expectOne(ADHERENTS).flush([{ userId: 4, name: 'Adherent A1', username: 'A1' }]);
      backend.expectOne(r => r.url === RESERVATIONS).flush([]);

      expect(composant.estBibliothecaire).toBeTrue();
      expect(composant.adherents.length).toBe(1);
      backend.verify();
    });
  });

  describe('Gestion des refus du serveur', () => {

    beforeEach(() => {
      connecter('User');
      fixture.detectChanges();
    });

    /**
     * Le defaut classique : oublier de remettre l'indicateur a false dans la
     * branche d'erreur, ce qui laisse tourner le spinner indefiniment.
     */
    it("affiche un message et arrete le chargement quand la liste est refusee", () => {
      backend.expectOne(LIVRES).flush([]);
      backend.expectOne(r => r.url === RESERVATIONS)
        .flush({ status: '403', message: 'Acces refuse.' },
               { status: 403, statusText: 'Forbidden' });

      expect(composant.chargement).toBeFalse();
      expect(composant.erreurChargement).toBeTruthy();
      expect(composant.reservations).toEqual([]);
      backend.verify();
    });

    /**
     * Un refus a la creation s'affiche a cote du formulaire et n'efface pas la
     * liste deja chargee : un 409 RG-03 est un fonctionnement normal, pas une
     * panne de l'ecran.
     */
    it("affiche le refus de creation sans vider la liste", () => {
      backend.expectOne(LIVRES).flush([]);
      backend.expectOne(r => r.url === RESERVATIONS).flush([
        { reservationId: 9, livreId: 1, adherentId: 4, statut: 'EN_ATTENTE' },
      ]);

      composant.surCreation({ livreId: 1 });

      backend.expectOne(RESERVATIONS)
        .flush({ status: '409', message: 'RG-03 : limite atteinte.' },
               { status: 409, statusText: 'Conflict' });

      expect(composant.erreurCreation).toContain('RG-03');
      expect(composant.envoiEnCours).toBeFalse();
      expect(composant.reservations.length).toBe(1);
      backend.verify();
    });
  });
});
