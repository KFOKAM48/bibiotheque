import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { Reservation, ReservationCreateRequest } from '../_model/reservation';
import { ReservationService } from './reservation.service';

describe('ReservationService', () => {
  let service: ReservationService;
  let httpTestingController: HttpTestingController;

  const reservation: Reservation = {
    id: 8,
    livreId: 12,
    adherentId: 4,
    dateReservation: '2026-09-11T10:00:00Z',
    dateExpiration: '2026-09-18T10:00:00Z',
    statut: 'EN_ATTENTE'
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(ReservationService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('requests all reservations with GET', () => {
    service.getReservations().subscribe(result => expect(result).toEqual([reservation]));

    const request = httpTestingController.expectOne(environment.api.reservations);
    expect(request.request.method).toBe('GET');
    request.flush([reservation]);
  });

  it('adds the status filter when requesting reservations', () => {
    service.getReservations('DISPONIBLE').subscribe();

    const request = httpTestingController.expectOne(req =>
      req.url === environment.api.reservations && req.params.get('statut') === 'DISPONIBLE');
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('creates a reservation with POST and the selected book and adherent', () => {
    const payload: ReservationCreateRequest = { livreId: 12, adherentId: 4 };
    service.create(payload).subscribe(result => expect(result).toEqual(reservation));

    const request = httpTestingController.expectOne(environment.api.reservations);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush(reservation);
  });

  it('cancels a reservation with PATCH', () => {
    service.cancel(8).subscribe(result => expect(result.statut).toBe('ANNULEE'));

    const request = httpTestingController.expectOne(`${environment.api.reservations}/8/annuler`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({});
    request.flush({ ...reservation, statut: 'ANNULEE' });
  });
});
