import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { FormsModule } from '@angular/forms';
 
import { ReservationComponent } from './reservation.component';
 
describe('ReservationComponent', () => {
  let component: ReservationComponent;
  let fixture: ComponentFixture<ReservationComponent>;
 
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ReservationComponent ],
      imports: [ HttpClientTestingModule, FormsModule ]
    })
    .compileComponents();
 
    fixture = TestBed.createComponent(ReservationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });
 
  it('should create', () => {
    expect(component).toBeTruthy();
  });
 
  it('le formulaire est invalide tant que livre ou adherent manque', () => {
    component.nouvelleReservation.livreId = null;
    component.nouvelleReservation.adherentId = 5;
    expect(component.formulaireValide).toBeFalse();
 
    component.nouvelleReservation.livreId = 1;
    expect(component.formulaireValide).toBeTrue();
  });
 
  it("n'autorise l'annulation que pour EN_ATTENTE ou DISPONIBLE", () => {
    expect(component.peutAnnuler({ statut: 'EN_ATTENTE' } as any)).toBeTrue();
    expect(component.peutAnnuler({ statut: 'DISPONIBLE' } as any)).toBeTrue();
    expect(component.peutAnnuler({ statut: 'ANNULEE' } as any)).toBeFalse();
    expect(component.peutAnnuler({ statut: 'EXPIREE' } as any)).toBeFalse();
    expect(component.peutAnnuler({ statut: 'HONOREE' } as any)).toBeFalse();
  });
});
