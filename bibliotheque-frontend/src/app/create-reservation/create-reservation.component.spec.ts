import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CreateReservationComponent } from './create-reservation.component';
import { ReservationRequest } from '../_model/reservation';
import { monterLeComposant } from '../_testing/socle-de-test';

/**
 * Tests du formulaire de creation.
 *
 * <p>Le comportement teste ici est celui que la seance 4 a introduit : le
 * formulaire ne demande un adherent qu'au bibliothecaire, et n'envoie
 * d'`adherentId` que dans ce cas (RS-04).
 */
describe('CreateReservationComponent', () => {

  let composant: CreateReservationComponent;
  let fixture: ComponentFixture<CreateReservationComponent>;

  /** Dernier corps emis vers le conteneur, ou null si rien n'a ete emis. */
  let emis: ReservationRequest | null;

  beforeEach(async () => {
    await monterLeComposant(CreateReservationComponent);

    fixture = TestBed.createComponent(CreateReservationComponent);
    composant = fixture.componentInstance;

    emis = null;
    composant.creer.subscribe(corps => emis = corps);
  });

  describe('Bibliothecaire : le formulaire complet', () => {

    beforeEach(() => {
      composant.estBibliothecaire = true;
    });

    it("exige qu'un adherent soit choisi avant de permettre la soumission", () => {
      composant.livreId = 7;
      composant.adherentId = null;

      expect(composant.soumissionPossible).toBeFalse();

      composant.adherentId = 25;
      expect(composant.soumissionPossible).toBeTrue();
    });

    it("emet livreId et adherentId", () => {
      composant.livreId = 7;
      composant.adherentId = 25;

      composant.soumettre();

      expect(emis).toEqual({ livreId: 7, adherentId: 25 });
    });

    it("affiche la liste deroulante des adherents", () => {
      fixture.detectChanges();

      expect(fixture.nativeElement.querySelector('#adherentId')).not.toBeNull();
    });
  });

  describe('Adherent : le formulaire reduit au livre', () => {

    beforeEach(() => {
      composant.estBibliothecaire = false;
    });

    /**
     * Le coeur du changement : sans champ « adherent » a remplir, le seul choix
     * du livre doit suffire. Si cette condition restait celle du bibliothecaire,
     * le bouton serait inerte pour toujours et l'ecran inutilisable.
     */
    it('permet la soumission des que le livre est choisi', () => {
      composant.livreId = 7;

      expect(composant.soumissionPossible).toBeTrue();
    });

    /** RS-04 : le corps ne porte aucune identite. */
    it("n'emet aucun adherentId", () => {
      composant.livreId = 7;

      composant.soumettre();

      expect(emis).toEqual({ livreId: 7 });
      expect(emis!.adherentId).toBeUndefined();
    });

    /**
     * Meme si un `adherentId` trainait dans l'etat du composant, il ne doit pas
     * partir : l'identite ne se decide pas cote client.
     */
    it("n'emet pas d'adherentId meme si le champ porte encore une valeur", () => {
      composant.livreId = 7;
      composant.adherentId = 999;

      composant.soumettre();

      expect(emis).toEqual({ livreId: 7 });
    });

    it("masque la liste deroulante des adherents", () => {
      fixture.detectChanges();

      expect(fixture.nativeElement.querySelector('#adherentId')).toBeNull();
      // Le choix du livre, lui, reste bien la.
      expect(fixture.nativeElement.querySelector('#livreId')).not.toBeNull();
    });
  });

  describe('Garde-fous communs', () => {

    it("n'emet rien tant que l'envoi precedent est en cours", () => {
      composant.estBibliothecaire = false;
      composant.livreId = 7;
      composant.envoiEnCours = true;

      composant.soumettre();

      expect(emis).toBeNull();
    });

    it("n'emet rien tant que les referentiels chargent", () => {
      composant.estBibliothecaire = false;
      composant.livreId = 7;
      composant.referentielsEnChargement = true;

      composant.soumettre();

      expect(emis).toBeNull();
    });
  });
});
