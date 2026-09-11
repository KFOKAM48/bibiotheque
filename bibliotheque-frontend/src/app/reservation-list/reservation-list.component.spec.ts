import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ReservationListComponent } from './reservation-list.component';
import { ReservationService } from '../_service/reservation.service';
import { Reservation } from '../_model/reservation';

/**
 * Tests du composant liste : le service est simulé, on vérifie les quatre
 * états exigés par l'écran (données, liste vide, erreur) et le filtre.
 */
describe('ReservationListComponent', () => {
  let component: ReservationListComponent;
  let fixture: ComponentFixture<ReservationListComponent>;
  let reservationServiceSimule: jasmine.SpyObj<ReservationService>;

  const reservations: Reservation[] = [
    { reservationId: 1, statut: 'EN_ATTENTE' } as Reservation,
    { reservationId: 2, statut: 'ANNULEE' } as Reservation
  ];

  beforeEach(async () => {
    reservationServiceSimule = jasmine.createSpyObj('ReservationService', ['getReservationsList']);

    await TestBed.configureTestingModule({
      declarations: [ReservationListComponent],
      providers: [{ provide: ReservationService, useValue: reservationServiceSimule }]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationListComponent);
    component = fixture.componentInstance;
  });

  it('doit afficher les données chargées et terminer le chargement', () => {
    reservationServiceSimule.getReservationsList.and.returnValue(of(reservations));

    component.ngOnInit();

    expect(component.reservations.length).toBe(2);
    expect(component.loading).toBeFalse();
    expect(component.error).toBe('');
  });

  it('doit afficher un message quand la liste est vide', () => {
    reservationServiceSimule.getReservationsList.and.returnValue(of([]));

    component.ngOnInit();

    expect(component.reservations.length).toBe(0);
    expect(component.loading).toBeFalse();
    // La liste filtrée est vide : le template affiche « Aucune réservation ».
    expect(component.filteredReservations.length).toBe(0);
  });

  it('doit renseigner un message d\'erreur quand le serveur est injoignable', () => {
    reservationServiceSimule.getReservationsList.and.returnValue(
      throwError({ status: 0, error: null })
    );

    component.ngOnInit();

    expect(component.loading).toBeFalse();
    expect(component.error).toContain('serveur ne répond pas');
  });

  it('le filtre par statut ne conserve que les réservations correspondantes', () => {
    reservationServiceSimule.getReservationsList.and.returnValue(of(reservations));

    component.ngOnInit();
    component.statutFilter = 'EN_ATTENTE';
    component.applyFilter();

    expect(component.filteredReservations.length).toBe(1);
    expect(component.filteredReservations[0].statut).toBe('EN_ATTENTE');
  });
});
