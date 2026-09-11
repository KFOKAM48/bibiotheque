import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { ReservationService } from './reservation.service';
import { environment } from '../../environments/environment';

/**
 * Tests du service HTTP du module Reservation.
 *
 * <p>Ils verifient que le client s'adresse bien a l'API securisee de la seance
 * 4 : la bonne URL, la bonne methode, et surtout le bon corps — un adherent ne
 * doit pas transmettre d'`adherentId` (RS-04).
 */
describe('ReservationService', () => {

  let service: ReservationService;
  let backend: HttpTestingController;

  const BASE = `${environment.apiUrl}/api/reservations`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReservationService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  describe('lister', () => {

    /**
     * Aucun `adherentId` n'est passe : c'est le serveur qui restreint la liste
     * aux reservations de l'appelant (RS-05). Un filtrage fait ici serait a la
     * fois inutile et faux, puisque les donnees seraient deja arrivees.
     */
    it('interroge GET /api/reservations sans filtre par adherent', () => {
      service.lister().subscribe();

      const requete = backend.expectOne(r => r.url === BASE);
      expect(requete.request.method).toBe('GET');
      expect(requete.request.params.has('adherentId')).toBeFalse();
      requete.flush([]);
    });

    it('transmet le statut en parametre de requete quand un filtre est choisi', () => {
      service.lister('EN_ATTENTE').subscribe();

      const requete = backend.expectOne(r => r.url === BASE);
      expect(requete.request.params.get('statut')).toBe('EN_ATTENTE');
      requete.flush([]);
    });
  });

  describe('creer', () => {

    /**
     * RS-04 cote client. Le corps ne porte que le livre : l'identite de
     * l'adherent est celle du jeton, cote serveur.
     */
    it("poste le seul livreId quand l'appelant reserve pour lui-meme", () => {
      service.creer({ livreId: 7 }).subscribe();

      const requete = backend.expectOne(BASE);
      expect(requete.request.method).toBe('POST');
      expect(requete.request.body).toEqual({ livreId: 7 });
      expect(requete.request.body.adherentId).toBeUndefined();
      requete.flush({});
    });

    /** Le bibliothecaire, lui, designe explicitement l'adherent. */
    it("poste livreId et adherentId quand un bibliothecaire reserve pour autrui", () => {
      service.creer({ livreId: 7, adherentId: 25 }).subscribe();

      const requete = backend.expectOne(BASE);
      expect(requete.request.body).toEqual({ livreId: 7, adherentId: 25 });
      requete.flush({});
    });

    /**
     * Le service ne traite pas les erreurs : il les laisse remonter au
     * conteneur, qui seul sait ou les afficher. Un 403 doit donc arriver
     * jusqu'a l'abonne.
     */
    it('laisse remonter un 403 a l\'appelant sans l\'avaler', () => {
      let statut = 0;
      service.creer({ livreId: 7, adherentId: 25 })
        .subscribe({ error: err => statut = err.status });

      backend.expectOne(BASE).flush({}, { status: 403, statusText: 'Forbidden' });

      expect(statut).toBe(403);
    });
  });

  describe('annuler', () => {

    it('appelle PATCH /api/reservations/{id}/annuler', () => {
      service.annuler(42).subscribe();

      const requete = backend.expectOne(`${BASE}/42/annuler`);
      expect(requete.request.method).toBe('PATCH');
      requete.flush({});
    });
  });
});
