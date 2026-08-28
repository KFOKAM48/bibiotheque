import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ReservationRequest } from '../_model/reservation';
import { StatutReservation } from '../_model/statut-reservation';
import { ReservationService } from './reservation.service';

describe('ReservationService', () => {
  let service: ReservationService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule]
    });
    service = TestBed.inject(ReservationService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('should request reservations with the selected status', () => {
    service.getReservations(StatutReservation.EN_ATTENTE).subscribe();

    const request = httpTestingController.expectOne(
      'http://localhost:8080/api/reservations?statut=EN_ATTENTE'
    );
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('should create a reservation through the reservation endpoint', () => {
    const payload: ReservationRequest = { livreId: 1, adherentId: 2 };

    service.createReservation(payload).subscribe();

    const request = httpTestingController.expectOne('http://localhost:8080/api/reservations');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(payload);
    request.flush({});
  });

  it('should cancel a reservation through the reservation endpoint', () => {
    service.cancelReservation(4).subscribe();

    const request = httpTestingController.expectOne('http://localhost:8080/api/reservations/4/annuler');
    expect(request.request.method).toBe('PATCH');
    request.flush({});
  });
});
