import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '../../environments/environment';
import { ReservationService } from './reservation.service';

/**
 * Verifie le contrat HTTP : methode, URL et parametres. Ce sont les trois
 * points sur lesquels une erreur ne se voit pas a la compilation.
 */
describe('ReservationService', () => {
  let service: ReservationService;
  let http: HttpTestingController;
  const base = `${environment.apiUrl}/api/reservations`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReservationService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('liste sans parametre statut quand aucun filtre n’est demande', () => {
    service.lister().subscribe();
    const requete = http.expectOne(r => r.url === base);
    expect(requete.request.method).toBe('GET');
    expect(requete.request.params.has('statut')).toBeFalse();
    requete.flush([]);
  });

  it('transmet le filtre en parametre de requete', () => {
    service.lister('EN_ATTENTE').subscribe();
    const requete = http.expectOne(r => r.url === base);
    expect(requete.request.params.get('statut')).toBe('EN_ATTENTE');
    requete.flush([]);
  });

  it('cree par POST sur la collection', () => {
    service.creer({ livreId: 102, adherentId: 151 }).subscribe();
    const requete = http.expectOne(base);
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual({ livreId: 102, adherentId: 151 });
    requete.flush({});
  });

  it('annule par PATCH sur /{id}/annuler', () => {
    service.annuler(28).subscribe();
    const requete = http.expectOne(`${base}/28/annuler`);
    expect(requete.request.method).toBe('PATCH');
    requete.flush({});
  });
});
