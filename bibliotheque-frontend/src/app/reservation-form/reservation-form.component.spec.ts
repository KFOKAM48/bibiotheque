import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { FormsModule } from '@angular/forms';
import { ReservationFormComponent } from './reservation-form.component';
import { environment } from '../../environments/environment';

describe('ReservationFormComponent - Règles métier', () => {
  let component: ReservationFormComponent;
  let fixture: ComponentFixture<ReservationFormComponent>;
  let httpMock: HttpTestingController;

 beforeEach(async () => {
   await TestBed.configureTestingModule({
     declarations: [ReservationFormComponent],
     imports: [HttpClientTestingModule, FormsModule]
   }).compileComponents();

   fixture = TestBed.createComponent(ReservationFormComponent);
   component = fixture.componentInstance;
   httpMock = TestBed.inject(HttpTestingController);
   fixture.detectChanges();

   // ⭐ Nettoyer les requêtes initiales
   const reqBooks = httpMock.match(`${environment.apiUrl}/admin/books`);
   reqBooks.forEach(r => r.flush([]));

   const reqUsers = httpMock.match(`${environment.apiUrl}/admin/users`);
   reqUsers.forEach(r => r.flush([]));
 });

  afterEach(() => {
    httpMock.verify();
  });

  // ============================================
  // VALIDATION : Bouton inactif si champs vides
  // ============================================
  it('VALIDATION : estValide() retourne false si livre non sélectionné', () => {
    component.selectedLivreId = null;
    component.selectedAdherentId = 1;
    expect(component.estValide()).toBe(false);
  });

  it('VALIDATION : estValide() retourne false si adhérent non sélectionné', () => {
    component.selectedLivreId = 1;
    component.selectedAdherentId = null;
    expect(component.estValide()).toBe(false);
  });

  it('VALIDATION : estValide() retourne false si les deux champs sont vides', () => {
    component.selectedLivreId = null;
    component.selectedAdherentId = null;
    expect(component.estValide()).toBe(false);
  });

  it('VALIDATION : estValide() retourne true si les deux champs sont remplis', () => {
    component.selectedLivreId = 1;
    component.selectedAdherentId = 1;
    expect(component.estValide()).toBe(true);
  });

  // ============================================
  // CRÉATION : Appel API
  // ============================================
  it('CREATION : creerReservation() doit appeler POST avec les bonnes données', () => {
    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;

    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ livreId: 1, adherentId: 2 });
    req.flush({ id: 1, statut: 'EN_ATTENTE' });
  });

  it('CREATION : creerReservation() ne doit rien faire si formulaire invalide', () => {
    component.selectedLivreId = null;
    component.selectedAdherentId = null;

    spyOn(window, 'alert');
    component.creerReservation();

    httpMock.expectNone(`${environment.apiUrl}/api/reservations`);
  });

  it('CREATION : creerReservation() doit émettre reservationCreee après succès', () => {
    spyOn(component.reservationCreee, 'emit');
    spyOn(window, 'alert');

    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;
    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush({ id: 1, statut: 'EN_ATTENTE' });

    expect(component.reservationCreee.emit).toHaveBeenCalled();
  });

  // ============================================
  // GESTION DES ERREURS 409 (Règles métier)
  // ============================================
  it('ERREUR 409 : doit afficher le message RG-01 (livre disponible)', () => {
    spyOn(window, 'alert');

    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;
    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush('RG-01: Le livre est disponible', { status: 409, statusText: 'Conflict' });

    expect(window.alert).toHaveBeenCalled();
    expect(window.alert).toHaveBeenCalledWith(jasmine.stringContaining('RG-01'));
  });

  it('ERREUR 409 : doit afficher le message RG-02 (réservation existante)', () => {
    spyOn(window, 'alert');

    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;
    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush('RG-02: Vous avez déjà une réservation', { status: 409, statusText: 'Conflict' });

    expect(window.alert).toHaveBeenCalledWith(jasmine.stringContaining('RG-02'));
  });

  it('ERREUR 409 : doit afficher le message RG-03 (quota atteint)', () => {
    spyOn(window, 'alert');

    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;
    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush('RG-03: Vous avez déjà 3 réservations', { status: 409, statusText: 'Conflict' });

    expect(window.alert).toHaveBeenCalledWith(jasmine.stringContaining('RG-03'));
  });

  // ============================================
  // GESTION DES ERREURS 404
  // ============================================
  it('ERREUR 404 : doit afficher un message adapté', () => {
    spyOn(window, 'alert');

    component.selectedLivreId = 999;
    component.selectedAdherentId = 2;
    component.creerReservation();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/reservations`);
    req.flush('Livre non trouvé', { status: 404, statusText: 'Not Found' });

    expect(window.alert).toHaveBeenCalledWith(jasmine.stringContaining('non trouvé'));
  });

  // ============================================
  // RÉINITIALISATION
  // ============================================
  it('RESET : reinitialiser() doit vider les champs', () => {
    component.selectedLivreId = 1;
    component.selectedAdherentId = 2;
    component.erreurMessage = 'Erreur';
    component.succesMessage = 'Succès';

    component.reinitialiser();

    expect(component.selectedLivreId).toBeNull();
    expect(component.selectedAdherentId).toBeNull();
    expect(component.erreurMessage).toBeNull();
    expect(component.succesMessage).toBeNull();
  });
});
