import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ReservationGestionComponent } from './reservation-gestion.component';

describe('ReservationGestionComponent', () => {
  let component: ReservationGestionComponent;
  let fixture: ComponentFixture<ReservationGestionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ReservationGestionComponent ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ReservationGestionComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
