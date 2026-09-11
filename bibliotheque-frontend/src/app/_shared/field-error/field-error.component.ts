import { Component } from '@angular/core';

/**
 * Message d'erreur d'un champ de formulaire.
 *
 * <p>Placé immédiatement sous le champ concerné, comme l'exige la consigne :
 * une erreur regroupée en haut du formulaire oblige à retrouver soi-même le
 * champ fautif.
 *
 * <p>`role="alert"` fait annoncer le message dès son apparition. L'icône
 * accompagne la couleur : l'information ne repose jamais sur le rouge seul.
 */
@Component({
  standalone: false,
  selector: 'app-field-error',
  template: `
    <p class="ds-error-msg" role="alert">
      <app-icon name="alert-circle" [size]="14"></app-icon>
      <ng-content></ng-content>
    </p>
  `
})
export class FieldErrorComponent { }
