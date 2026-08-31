import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { RouterModule } from '@angular/router';

import { AppComponent } from './app.component';
import { HeaderComponent } from './header/header.component';
import { IconComponent } from './_shared/icon/icon.component';
import { ToastContainerComponent } from './_shared/toast/toast-container.component';

describe('AppComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RouterModule.forRoot([])],
      declarations: [AppComponent, HeaderComponent, IconComponent, ToastContainerComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('se monte', () => {
    const fixture = TestBed.createComponent(AppComponent);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('rend la coquille : navigation, zone de contenu et point d\'ancrage des notifications', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const rendu = fixture.nativeElement as HTMLElement;

    expect(rendu.querySelector('app-header')).toBeTruthy();
    expect(rendu.querySelector('main#contenu')).toBeTruthy();
    expect(rendu.querySelector('app-toasts')).toBeTruthy();
  });

  it("expose un lien d'evitement vers le contenu, pour la navigation au clavier", () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const lien = (fixture.nativeElement as HTMLElement).querySelector('.ds-skip-link');

    expect(lien).toBeTruthy();
    expect(lien?.getAttribute('href')).toBe('#contenu');
  });
});
