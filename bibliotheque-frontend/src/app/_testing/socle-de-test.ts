import { Type } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { FormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';

import { IconComponent } from '../_shared/icon/icon.component';
import { PasswordInputComponent } from '../_shared/password-input/password-input.component';
import { ConfirmDialogComponent } from '../_shared/confirm-dialog/confirm-dialog.component';
import { ToastContainerComponent } from '../_shared/toast/toast-container.component';
import { EmptyStateComponent } from '../_shared/empty-state/empty-state.component';
import { ErrorStateComponent } from '../_shared/error-state/error-state.component';
import { FieldErrorComponent } from '../_shared/field-error/field-error.component';
import { DateFrPipe } from '../_shared/date-fr.pipe';
import { JaugeComponent } from '../_shared/jauge/jauge.component';
import { BookFormComponent } from '../book-form/book-form.component';
import { UserFormComponent } from '../user-form/user-form.component';

/**
 * Socle commun aux tests de composant.
 *
 * <p>Les tests générés par le CLI n'avaient jamais été câblés : chacun
 * déclarait son composant et rien d'autre. Dix d'entre eux échouaient déjà
 * avant cette refonte — `HttpClient`, `Router` et `ActivatedRoute` n'étaient
 * fournis nulle part — et les briques partagées du design system en auraient
 * fait échouer davantage, leurs balises étant inconnues du module de test.
 *
 * <p>Cette fonction rassemble ce dont un écran a besoin pour se monter :
 * <ul>
 *   <li>les composants partagés, présents dans presque tous les gabarits ;</li>
 *   <li>`FormsModule`, pour `ngModel` ;</li>
 *   <li>`RouterModule`, pour `routerLink` et `routerLinkActive` ;</li>
 *   <li>un `HttpClient` adossé au backend de test, qui intercepte les requêtes
 *       du `ngOnInit` au lieu de les envoyer sur le réseau.</li>
 * </ul>
 *
 * <p>Ce sont des tests de montage : ils vérifient qu'un écran se construit et
 * que son gabarit compile. C'est peu, mais c'est exactement ce qui casse quand
 * une expression de template devient fausse — comme
 * `user.role[0].roleName` sur un tableau vide.
 */
export function monterLeComposant<T>(composant: Type<T>, ...enfants: Type<unknown>[]) {
  return TestBed.configureTestingModule({
    declarations: [
      composant,
      // Composants enfants propres a l'ecran teste. Un conteneur comme
      // `ReservationsComponent` ne se monte pas sans eux : ses balises
      // resteraient inconnues du module de test.
      ...enfants,
      IconComponent,
      PasswordInputComponent,
      ConfirmDialogComponent,
      ToastContainerComponent,
      EmptyStateComponent,
      ErrorStateComponent,
      FieldErrorComponent,
      DateFrPipe,
      JaugeComponent,
      BookFormComponent,
      UserFormComponent,
    ],
    imports: [
      FormsModule,
      RouterModule.forRoot([]),
    ],
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
    ],
  }).compileComponents();
}
