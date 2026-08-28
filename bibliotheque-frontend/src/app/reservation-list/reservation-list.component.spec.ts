import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Reservation } from '../_model/reservation';
import { StatutReservation } from '../_model/statut-reservation';
import { ReservationListComponent } from './reservation-list.component';

describe('ReservationListComponent', () => {
  let component: ReservationListComponent;
  let fixture: ComponentFixture<ReservationListComponent>;

  const reservation: Reservation = {
    id: 1,
    livreId: 2,
    livreTitre: '1984',
    adherentId: 3,
    adherentNom: 'Jean Dupont',
    dateReservation: new Date('2026-08-20'),
    dateExpiration: new Date('2026-08-27'),
    statut: StatutReservation.EN_ATTENTE
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ReservationListComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationListComponent);
    component = fixture.componentInstance;
  });

  it('should show the cancellation action only for an active reservation', () => {
    component.reservations = [reservation];
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button')).not.toBeNull();

    component.reservations = [{ ...reservation, statut: StatutReservation.ANNULEE }];
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button')).toBeNull();
  });

  it('should request confirmation before emitting the cancellation', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    spyOn(component.cancelled, 'emit');

    component.cancel(reservation);

    expect(window.confirm).toHaveBeenCalled();
    expect(component.cancelled.emit).toHaveBeenCalledWith(1);
  });
});
