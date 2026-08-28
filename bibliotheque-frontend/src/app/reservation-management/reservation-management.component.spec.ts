import { HttpErrorResponse } from '@angular/common/http';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { of, throwError } from 'rxjs';
import { BooksService } from '../_service/books.service';
import { ReservationService } from '../_service/reservation.service';
import { UsersService } from '../_service/users.service';
import { StatutReservation } from '../_model/statut-reservation';
import { ReservationManagementComponent } from './reservation-management.component';

describe('ReservationManagementComponent', () => {
  let component: ReservationManagementComponent;
  let fixture: ComponentFixture<ReservationManagementComponent>;
  let reservationService: jasmine.SpyObj<ReservationService>;

  beforeEach(async () => {
    reservationService = jasmine.createSpyObj<ReservationService>(
      'ReservationService',
      ['getReservations', 'createReservation', 'cancelReservation']
    );
    const booksService = jasmine.createSpyObj<BooksService>('BooksService', ['getBooksList']);
    const usersService = jasmine.createSpyObj<UsersService>('UsersService', ['getUsersList']);

    reservationService.getReservations.and.returnValue(of([]));
    reservationService.createReservation.and.returnValue(of({} as any));
    reservationService.cancelReservation.and.returnValue(of({} as any));
    booksService.getBooksList.and.returnValue(of([]));
    usersService.getUsersList.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      declarations: [ReservationManagementComponent],
      imports: [FormsModule],
      providers: [
        { provide: ReservationService, useValue: reservationService },
        { provide: BooksService, useValue: booksService },
        { provide: UsersService, useValue: usersService }
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationManagementComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should load reservations independently from form options', () => {
    expect(reservationService.getReservations).toHaveBeenCalledWith(undefined);
    expect(component.reservationsLoading).toBeFalse();
    expect(component.optionsLoading).toBeFalse();
  });

  it('should show the business message returned by a 409 response', () => {
    reservationService.createReservation.and.returnValue(throwError(() => new HttpErrorResponse({
      status: 409,
      error: { message: 'RG-01 : Le livre est disponible' }
    })));

    component.createReservation({ livreId: 1, adherentId: 2 });

    expect(component.formErrorMessage).toBe('RG-01 : Le livre est disponible');
  });

  it('should reset the filter and refresh the list after creation', () => {
    component.selectedStatus = StatutReservation.EXPIREE;
    reservationService.getReservations.calls.reset();

    component.createReservation({ livreId: 1, adherentId: 2 });

    expect(component.selectedStatus).toBe('');
    expect(reservationService.getReservations).toHaveBeenCalledWith(undefined);
  });

  it('should refresh the current filter after cancellation', () => {
    component.selectedStatus = StatutReservation.EN_ATTENTE;
    reservationService.getReservations.calls.reset();

    component.cancelReservation(1);

    expect(reservationService.getReservations).toHaveBeenCalledWith(StatutReservation.EN_ATTENTE);
  });
});
