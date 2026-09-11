import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { ReservationContainerComponent } from './reservation-container.component';
import { ReservationListComponent } from '../reservation-list/reservation-list.component';
import { ReservationFormComponent } from '../reservation-form/reservation-form.component';
import { FormsModule } from '@angular/forms';
import { environment } from '../../environments/environment';

describe('ReservationContainerComponent - Les 4 états', () => {
  let component: ReservationContainerComponent;
  let fixture: ComponentFixture<ReservationContainerComponent>;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [
        ReservationContainerComponent,
        ReservationListComponent,
        ReservationFormComponent
      ],
      imports: [HttpClientTestingModule, FormsModule]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationContainerComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();

    // ⭐ Nettoyer les requêtes initiales (books + users du formulaire)
    const reqBooks = httpMock.match(`${environment.apiUrl}/admin/books`);
    reqBooks.forEach(r => r.flush([]));

    const reqUsers = httpMock.match(`${environment.apiUrl}/admin/users`);
    reqUsers.forEach(r => r.flush([]));
  });
  afterEach(() => {
    httpMock.verify();
  });

  // ============================================
  // ÉTAT 1 : CHARGEMENT
  // ============================================
  it('ETAT CHARGEMENT : loading doit être true au démarrage', () => {
    fixture.detectChanges();
    expect(component.loading).toBe(true);

    // Nettoyer la requête en attente
    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush([]);
  });

  it('ETAT CHARGEMENT : le spinner doit être visible dans le HTML', () => {
    fixture.detectChanges();

    const spinner = fixture.nativeElement.querySelector('.spinner-border');
    expect(spinner).toBeTruthy();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush([]);
  });

  // ============================================
  // ÉTAT 2 : DONNÉES
  // ============================================
  it('ETAT DONNEES : les réservations doivent s\'afficher après chargement', () => {
    fixture.detectChanges();

    const mockReservations = [
      { id: 1, livreTitre: 'L1', adherentNom: 'A1', statut: 'EN_ATTENTE',
        dateReservation: new Date(), dateExpiration: new Date() }
    ];

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush(mockReservations);

    fixture.detectChanges();

    expect(component.loading).toBe(false);
    expect(component.reservations.length).toBe(1);
    expect(component.reservations[0].livreTitre).toBe('L1');
  });

  // ============================================
  // ÉTAT 3 : LISTE VIDE
  // ============================================
  it('ETAT LISTE VIDE : doit afficher "Aucune réservation"', () => {
    fixture.detectChanges();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush([]);

    fixture.detectChanges();

    expect(component.reservations.length).toBe(0);
    expect(component.loading).toBe(false);

    const html = fixture.nativeElement.textContent;
    expect(html).toContain('Aucune réservation');
  });

  // ============================================
  // ÉTAT 4 : ERREUR
  // ============================================
  it('ETAT ERREUR : doit afficher un message si le serveur est injoignable', () => {
    fixture.detectChanges();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.error(new ErrorEvent('Network error'), { status: 0 });

    fixture.detectChanges();

    expect(component.loading).toBe(false);
    expect(component.error).toBeTruthy();
    expect(component.error).toContain('Impossible de contacter le serveur');
  });

  it('ETAT ERREUR : doit afficher le bouton "Réessayer"', () => {
    fixture.detectChanges();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.error(new ErrorEvent('Network error'), { status: 0 });

    fixture.detectChanges();

    const html = fixture.nativeElement.textContent;
    expect(html).toContain('Réessayer');
  });

  // ============================================
  // FILTRE PAR STATUT
  // ============================================
  it('FILTRE : onStatutChange() doit recharger avec le bon statut', () => {
    fixture.detectChanges();

    const req1 = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req1.flush([]);

    component.onStatutChange('EN_ATTENTE');

    const req2 = httpMock.expectOne(
      `${environment.apiUrl}/api/reservations?statut=EN_ATTENTE`
    );
    expect(req2.request.method).toBe('GET');
    req2.flush([]);
  });
});
