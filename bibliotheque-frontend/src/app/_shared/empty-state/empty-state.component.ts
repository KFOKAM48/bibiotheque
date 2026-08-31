import { Component, Input } from '@angular/core';
import { IconName } from '../icon/icon.component';

/**
 * Liste vide.
 *
 * <p>Le texte est fourni par l'appelant, jamais générique : « Aucun livre dans
 * le catalogue » et « Aucune réservation en attente » ne disent pas la même
 * chose, et la consigne interdit de servir le même message partout. Le contenu
 * projeté accueille l'action qui sort de l'impasse — ajouter un livre, effacer
 * un filtre.
 */
@Component({
  standalone: false,
  selector: 'app-empty-state',
  template: `
    <div class="ds-state" role="status">
      <span class="ds-state__icon">
        <app-icon [name]="icon" [size]="26"></app-icon>
      </span>
      <div>
        <p class="ds-state__title">{{ title }}</p>
        <p *ngIf="text" class="ds-state__text">{{ text }}</p>
      </div>
      <ng-content></ng-content>
    </div>
  `
})
export class EmptyStateComponent {
  @Input() icon: IconName = 'inbox';
  @Input({ required: true }) title!: string;
  @Input() text = '';
}
