import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { ReservationService } from './reservation.service';
import { Reservation } from '../_model/reservation';

/**
 * Tests du service réservation : les appels HTTP sont interceptés par
 * HttpTestingController, aucun backend ne tourne pendant les tests.
 */
describe('ReservationService', () => {
  let service: ReservationService;
  let httpMock: HttpTestingController;

  const URL_BASE = 'http://localhost:8080/api/reservations';

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [ReservationService]
    });
    service = TestBed.inject(ReservationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('doit être créé', () => {
    expect(service).toBeTruthy();
  });

  it('getReservationsList doit faire un GET sur /api/reservations', () => {
    const simulations: Reservation[] = [
      { reservationId: 1, statut: 'EN_ATTENTE' } as Reservation,
      { reservationId: 2, statut: 'ANNULEE' } as Reservation
    ];

    service.getReservationsList().subscribe(donnees => {
      expect(donnees).toEqual(simulations);
    });

    const requete = httpMock.expectOne(URL_BASE);
    expect(requete.request.method).toBe('GET');
    requete.flush(simulations);
  });

  it('getReservationsByStatut doit transmettre le statut en paramètre', () => {
    service.getReservationsByStatut('EN_ATTENTE').subscribe(donnees => {
      expect(donnees.length).toBe(1);
    });

    const requete = httpMock.expectOne(`${URL_BASE}?statut=EN_ATTENTE`);
    expect(requete.request.method).toBe('GET');
    requete.flush([{ reservationId: 1, statut: 'EN_ATTENTE' }]);
  });

  it('createReservation doit poster le livre et l\'adhérent', () => {
    const demande = { livreId: 11, adherentId: 2 };

    service.createReservation(demande).subscribe(reponse => {
      expect(reponse).toBeTruthy();
    });

    const requete = httpMock.expectOne(URL_BASE);
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual(demande);
    requete.flush({});
  });

  it('annulerReservation doit appeler PATCH /api/reservations/{id}/annuler', () => {
    service.annulerReservation(7).subscribe(reponse => {
      expect(reponse).toBeTruthy();
    });

    const requete = httpMock.expectOne(`${URL_BASE}/7/annuler`);
    expect(requete.request.method).toBe('PATCH');
    requete.flush({});
  });
});
