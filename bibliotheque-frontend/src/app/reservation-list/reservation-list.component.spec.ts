import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { ReservationListComponent } from './reservation-list.component';
import { environment } from '../../environments/environment';

describe('ReservationListComponent - Règles métier', () => {
  let component: ReservationListComponent;
  let fixture: ComponentFixture<ReservationListComponent>;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ReservationListComponent],
      imports: [HttpClientTestingModule]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationListComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
  });

  // ============================================
  // RÈGLE : Bouton "Annuler" visible uniquement pour EN_ATTENTE et DISPONIBLE
  // ============================================
  it('RG : peutAnnuler() doit retourner true pour EN_ATTENTE', () => {
    expect(component.peutAnnuler('EN_ATTENTE')).toBe(true);
  });

  it('RG : peutAnnuler() doit retourner true pour DISPONIBLE', () => {
    expect(component.peutAnnuler('DISPONIBLE')).toBe(true);
  });

  it('RG : peutAnnuler() doit retourner false pour ANNULEE', () => {
    expect(component.peutAnnuler('ANNULEE')).toBe(false);
  });

  it('RG : peutAnnuler() doit retourner false pour EXPIREE', () => {
    expect(component.peutAnnuler('EXPIREE')).toBe(false);
  });

  it('RG : peutAnnuler() doit retourner false pour HONOREE', () => {
    expect(component.peutAnnuler('HONOREE')).toBe(false);
  });

  // ============================================
  // RÈGLE : Annulation avec confirmation
  // ============================================
  it('RG : annulerReservation() doit demander confirmation', () => {
    spyOn(window, 'confirm').and.returnValue(false);

    component.annulerReservation(1, 'L1');

    expect(window.confirm).toHaveBeenCalled();
  });

  it('RG : annulerReservation() ne doit PAS appeler l\'API si non confirmé', () => {
    spyOn(window, 'confirm').and.returnValue(false);

    component.annulerReservation(1, 'L1');

    httpMock.expectNone(`${environment.apiUrl}/api/reservations/1/annuler`);
  });

  it('RG : annulerReservation() doit appeler PATCH si confirmé', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    spyOn(window, 'alert');

    component.annulerReservation(1, 'L1');

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations/1/annuler`);
    expect(req.request.method).toBe('PATCH');
    req.flush({});
  });

  it('RG : annulerReservation() doit afficher le message d\'erreur 409', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    const alertSpy = spyOn(window, 'alert');

    component.annulerReservation(1, 'L1');

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations/1/annuler`);
    req.flush('RG-05: Impossible d\'annuler', { status: 409, statusText: 'Conflict' });

    expect(alertSpy).toHaveBeenCalled();
    expect(alertSpy.calls.mostRecent().args[0]).toContain('RG-05');
  });

  // ============================================
  // RÈGLE : Émission de l'événement après annulation
  // ============================================
  it('RG : annulerReservation() doit émettre reservationAnnulee après succès', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    spyOn(window, 'alert');
    spyOn(component.reservationAnnulee, 'emit');

    component.annulerReservation(1, 'L1');

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations/1/annuler`);
    req.flush({});

    expect(component.reservationAnnulee.emit).toHaveBeenCalled();
  });
});
