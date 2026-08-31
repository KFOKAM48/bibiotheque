import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BorrowBookComponent } from './borrow-book.component';
import { monterLeComposant } from '../_testing/socle-de-test';

describe('BorrowBookComponent', () => {
  let component: BorrowBookComponent;
  let fixture: ComponentFixture<BorrowBookComponent>;

  beforeEach(async () => {
    await monterLeComposant(BorrowBookComponent);

    fixture = TestBed.createComponent(BorrowBookComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('se monte et rend son gabarit', () => {
    expect(component).toBeTruthy();
    expect(fixture.nativeElement).toBeTruthy();
  });
});
