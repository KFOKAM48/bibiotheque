import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { ReservationService } from './reservation.service';
import { ReservationRequest } from '../_model/reservation';

describe('ReservationService', () => {
  let service: ReservationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule]
    });
    service = TestBed.inject(ReservationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  // ==================== GET /api/reservations ====================

  describe('getAll', () => {
    it('should fetch all reservations via GET', () => {
      service.getAll().subscribe();

      const req = httpMock.expectOne(r => r.url.includes('/api/reservations'));
      expect(req.request.method).toBe('GET');
      req.flush([]);
    });

    it('should include statut query param when provided', () => {
      service.getAll('EN_ATTENTE').subscribe();

      const req = httpMock.expectOne(r =>
        r.url.includes('/api/reservations') && r.params.get('statut') === 'EN_ATTENTE'
      );
      expect(req.request.method).toBe('GET');
      req.flush([]);
    });

    it('should include adherentId query param when provided', () => {
      service.getAll(undefined, 10).subscribe();

      const req = httpMock.expectOne(r =>
        r.url.includes('/api/reservations') && r.params.get('adherentId') === '10'
      );
      expect(req.request.method).toBe('GET');
      req.flush([]);
    });
  });

  // ==================== GET /api/reservations/{id} ====================

  describe('getById', () => {
    it('should fetch reservation by id via GET', () => {
      service.getById(1).subscribe();

      const req = httpMock.expectOne(r =>
        r.url.includes('/api/reservations/1')
      );
      expect(req.request.method).toBe('GET');
      req.flush({ id: 1, livreId: 1, adherentId: 10, statut: 'EN_ATTENTE' });
    });
  });

  // ==================== POST /api/reservations ====================

  describe('create', () => {
    it('should create reservation via POST', () => {
      const request: ReservationRequest = { livreId: 1, adherentId: 10 };

      service.create(request).subscribe();

      const req = httpMock.expectOne(r => r.url.includes('/api/reservations'));
      expect(req.request.method).toBe('POST');
      expect(req.request.body.livreId).toBe(1);
      req.flush({ id: 1, livreId: 1, adherentId: 10, statut: 'EN_ATTENTE' });
    });
  });

  // ==================== PATCH /api/reservations/{id}/annuler ====================

  describe('annuler', () => {
    it('should cancel reservation via PATCH', () => {
      service.annuler(5).subscribe();

      const req = httpMock.expectOne(r =>
        r.url.includes('/api/reservations/5/annuler')
      );
      expect(req.request.method).toBe('PATCH');
      req.flush({ id: 5, statut: 'ANNULEE' });
    });
  });

  // ==================== DELETE /api/reservations/{id} ====================

  describe('delete', () => {
    it('should delete reservation via DELETE', () => {
      service.delete(3).subscribe();

      const req = httpMock.expectOne(r =>
        r.url.includes('/api/reservations/3')
      );
      expect(req.request.method).toBe('DELETE');
      req.flush(null);
    });
  });
});
