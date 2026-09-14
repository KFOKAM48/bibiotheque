import { of, throwError } from 'rxjs';
import { BooksService } from '../_service/books.service';
import { LanguageService } from '../_service/language.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';
import { ReservationsComponent } from './reservations.component';

describe('ReservationsComponent', () => {
  let component: ReservationsComponent;
  let reservationService: jasmine.SpyObj<ReservationService>;
  let booksService: jasmine.SpyObj<BooksService>;
  let usersService: jasmine.SpyObj<UsersService>;

  beforeEach(() => {
    reservationService = jasmine.createSpyObj('ReservationService', ['getReservations', 'create', 'cancel']);
    booksService = jasmine.createSpyObj('BooksService', ['getBooksList']);
    usersService = jasmine.createSpyObj('UsersService', ['getUsersList']);
    component = new ReservationsComponent(
      reservationService, booksService, usersService,
      jasmine.createSpyObj<LanguageService>('LanguageService', ['translate'])
    );
  });

  it('loads reservations, books and users for the reservation screen', () => {
    reservationService.getReservations.and.returnValue(of([{
      id: 1, livreId: 10, adherentId: 4, dateReservation: '2026-09-11',
      dateExpiration: '2026-09-18', statut: 'EN_ATTENTE'
    }]));
    booksService.getBooksList.and.returnValue(of([{ bookId: 10, bookName: 'Dune' } as any]));
    usersService.getUsersList.and.returnValue(of([{ userId: 4, username: 'adherent' } as any]));

    component.load();

    expect(reservationService.getReservations).toHaveBeenCalledWith(undefined);
    expect(component.reservations.length).toBe(1);
    expect(component.books[0].bookName).toBe('Dune');
    expect(component.users[0].userId).toBe(4);
    expect(component.loading).toBeFalse();
  });

  it('shows a message when reservation loading fails', () => {
    reservationService.getReservations.and.returnValue(throwError(() => new Error('Backend unavailable')));
    booksService.getBooksList.and.returnValue(of([]));
    usersService.getUsersList.and.returnValue(of([]));

    component.load();

    expect(component.loading).toBeFalse();
    expect(component.loadError).toContain('Impossible de joindre le serveur');
  });

  it('creates a reservation then reloads the reservation list', () => {
    reservationService.create.and.returnValue(of({} as any));
    spyOn(component, 'load');

    component.create({ livreId: 10, adherentId: 4 });

    expect(reservationService.create).toHaveBeenCalledWith({ livreId: 10, adherentId: 4 });
    expect(component.successMessage).toBe('Réservation créée avec succès.');
    expect(component.submitting).toBeFalse();
    expect(component.load).toHaveBeenCalled();
  });
});
