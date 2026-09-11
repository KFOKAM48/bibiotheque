import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ReservationCancelComponent } from './reservation-cancel.component';
import { ReservationService } from '../_service/reservation.service';
import { Reservation } from '../_model/reservation';

/**
 * Tests du bouton d'annulation : visible seulement pour les statuts
 * EN_ATTENTE / DISPONIBLE (RG-05), confirmation avant l'appel, message
 * du serveur affiché en cas de refus.
 */
describe('ReservationCancelComponent', () => {
  let component: ReservationCancelComponent;
  let fixture: ComponentFixture<ReservationCancelComponent>;
  let reservationServiceSimule: jasmine.SpyObj<ReservationService>;

  function uneReservation(statut: string): Reservation {
    return { reservationId: 1, statut } as Reservation;
  }

  beforeEach(async () => {
    reservationServiceSimule = jasmine.createSpyObj('ReservationService', ['annulerReservation']);

    await TestBed.configureTestingModule({
      declarations: [ReservationCancelComponent],
      providers: [{ provide: ReservationService, useValue: reservationServiceSimule }]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationCancelComponent);
    component = fixture.componentInstance;
  });

  it('l\'annulation est permise pour une réservation EN_ATTENTE (RG-05)', () => {
    component.reservation = uneReservation('EN_ATTENTE');
    expect(component.canCancel()).toBeTrue();
  });

  it('l\'annulation est permise pour une réservation DISPONIBLE (RG-05)', () => {
    component.reservation = uneReservation('DISPONIBLE');
    expect(component.canCancel()).toBeTrue();
  });

  it('l\'annulation est refusée pour une réservation ANNULEE (RG-05)', () => {
    component.reservation = uneReservation('ANNULEE');
    expect(component.canCancel()).toBeFalse();
  });

  it('la confirmation est demandée avant l\'appel à l\'API', () => {
    component.reservation = uneReservation('EN_ATTENTE');

    component.demanderAnnulation();

    expect(component.confirmOuverte).toBeTrue();
    expect(reservationServiceSimule.annulerReservation).not.toHaveBeenCalled();
  });

  it('fermer la confirmation n\'appelle pas l\'API', () => {
    component.reservation = uneReservation('EN_ATTENTE');
    component.demanderAnnulation();

    component.fermerConfirmation();

    expect(component.confirmOuverte).toBeFalse();
    expect(reservationServiceSimule.annulerReservation).not.toHaveBeenCalled();
  });

  it('après une annulation acceptée, l\'évènement de mise à jour est émis', () => {
    reservationServiceSimule.annulerReservation.and.returnValue(of({}));
    component.reservation = uneReservation('EN_ATTENTE');
    let evenementEmis = false;
    component.annulationEffectuee.subscribe(() => evenementEmis = true);

    component.annuler();

    expect(reservationServiceSimule.annulerReservation).toHaveBeenCalledWith(1);
    expect(evenementEmis).toBeTrue();
  });

  it('un refus 409 affiche le message du serveur', () => {
    reservationServiceSimule.annulerReservation.and.returnValue(
      throwError({ status: 409, error: { message: 'Cette réservation est déjà "ANNULEE" et ne peut plus être modifiée.' } })
    );
    component.reservation = uneReservation('EN_ATTENTE');

    component.annuler();

    expect(component.loading).toBeFalse();
    expect(component.errorMessage).toContain('ne peut plus être modifiée');
  });
});
