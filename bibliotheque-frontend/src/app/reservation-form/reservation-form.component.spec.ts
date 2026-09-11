import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ReservationFormComponent } from './reservation-form.component';
import { ReservationService } from '../_service/reservation.service';
import { BooksService } from '../_service/books.service';
import { UsersService } from '../_service/users.service';
import { Books } from '../_model/books';
import { Users } from '../_model/users';

/**
 * Tests du formulaire de création : validation des champs, succès et
 * affichage du refus métier renvoyé par l'API (409).
 */
describe('ReservationFormComponent', () => {
  let component: ReservationFormComponent;
  let fixture: ComponentFixture<ReservationFormComponent>;
  let reservationServiceSimule: jasmine.SpyObj<ReservationService>;
  let booksServiceSimule: jasmine.SpyObj<BooksService>;
  let usersServiceSimule: jasmine.SpyObj<UsersService>;

  beforeEach(async () => {
    reservationServiceSimule = jasmine.createSpyObj('ReservationService', ['createReservation']);
    booksServiceSimule = jasmine.createSpyObj('BooksService', ['getBooksList']);
    usersServiceSimule = jasmine.createSpyObj('UsersService', ['getUsersList']);

    booksServiceSimule.getBooksList.and.returnValue(of([new Books()]));
    usersServiceSimule.getUsersList.and.returnValue(of([new Users()]));

    await TestBed.configureTestingModule({
      declarations: [ReservationFormComponent],
      providers: [
        { provide: ReservationService, useValue: reservationServiceSimule },
        { provide: BooksService, useValue: booksServiceSimule },
        { provide: UsersService, useValue: usersServiceSimule }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationFormComponent);
    component = fixture.componentInstance;
  });

  it('le formulaire est invalide tant que les deux champs ne sont pas remplis', () => {
    component.reservation.livreId = undefined!;
    component.reservation.adherentId = undefined!;

    expect(component.isFormValid()).toBeFalse();
  });

  it('le formulaire devient valide quand livre et adhérent sont sélectionnés', () => {
    component.reservation.livreId = 11;
    component.reservation.adherentId = 2;

    expect(component.isFormValid()).toBeTrue();
  });

  it('ne soumet rien et affiche un message si le formulaire est incomplet', () => {
    component.reservation.livreId = undefined!;

    component.onSubmit();

    expect(reservationServiceSimule.createReservation).not.toHaveBeenCalled();
    expect(component.errorMessage).toContain('sélectionner un livre et un adhérent');
  });

  it('après un succès, le message de succès est affiché et l\'évènement est émis', () => {
    reservationServiceSimule.createReservation.and.returnValue(of({}));
    component.reservation.livreId = 11;
    component.reservation.adherentId = 2;
    let evenementEmis = false;
    component.reservationCreee.subscribe(() => evenementEmis = true);

    component.onSubmit();

    expect(component.successMessage).toContain('succès');
    expect(component.errorMessage).toBe('');
    expect(evenementEmis).toBeTrue();
  });

  it('un refus métier 409 affiche le message lisible renvoyé par le serveur', () => {
    reservationServiceSimule.createReservation.and.returnValue(
      throwError({ status: 409, error: { message: 'Ce livre est disponible (3 exemplaire(s) en stock).' } })
    );
    component.reservation.livreId = 10;
    component.reservation.adherentId = 2;

    component.onSubmit();

    expect(component.loading).toBeFalse();
    expect(component.errorMessage).toBe('Ce livre est disponible (3 exemplaire(s) en stock).');
  });
});
