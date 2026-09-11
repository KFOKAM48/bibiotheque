import { Component, EventEmitter, Input, Output } from '@angular/core';

/**
 * Échec de chargement, avec la possibilité de réessayer.
 *
 * <p>Le message vient de `messageErreur()`, donc du serveur lorsqu'il en a
 * formulé un : c'est lui qui nomme la règle enfreinte ou la cause du refus. Il
 * est affiché tel quel — la consigne interdit expressément de le remplacer par
 * un « une erreur est survenue » qui n'apprend rien.
 */
@Component({
  standalone: false,
  selector: 'app-error-state',
  template: `
    <div class="ds-state" role="alert">
      <span class="ds-state__icon ds-state__icon--danger">
        <app-icon name="alert-triangle" [size]="26"></app-icon>
      </span>
      <div>
        <p class="ds-state__title">{{ title }}</p>
        <p class="ds-state__text">{{ message }}</p>
      </div>
      <button *ngIf="retryable"
              type="button"
              class="btn btn-secondary"
              (click)="retry.emit()">
        <app-icon name="refresh" [size]="16"></app-icon>
        Réessayer
      </button>
    </div>
  `
})
export class ErrorStateComponent {
  @Input() title = 'Chargement impossible';
  @Input({ required: true }) message!: string;
  @Input() retryable = true;

  @Output() retry = new EventEmitter<void>();
}
