import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormsModule } from '@angular/forms';
import { ReservationFormComponent } from './reservation-form.component';

describe('ReservationFormComponent', () => {
  let component: ReservationFormComponent;
  let fixture: ComponentFixture<ReservationFormComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ReservationFormComponent],
      imports: [FormsModule]
    }).compileComponents();

    fixture = TestBed.createComponent(ReservationFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should keep the submit button disabled while a field is missing', () => {
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('button[type="submit"]');
    expect(button.disabled).toBeTrue();

    component.selectedBookId = 1;
    component.selectedAdherentId = 2;
    fixture.detectChanges();

    expect(button.disabled).toBeFalse();
  });

  it('should emit only the two identifiers', () => {
    spyOn(component.submitted, 'emit');
    component.selectedBookId = 1;
    component.selectedAdherentId = 2;

    component.submit();

    expect(component.submitted.emit).toHaveBeenCalledWith({ livreId: 1, adherentId: 2 });
  });
});
