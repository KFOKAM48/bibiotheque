import { Component } from '@angular/core';
import { IconName } from '../icon/icon.component';
import { Toast, ToastService } from './toast.service';

/**
 * Point d'affichage des notifications, monté une seule fois dans la coquille
 * de l'application.
 *
 * <p>`aria-live="polite"` fait annoncer le message par les lecteurs d'écran
 * sans interrompre ce qui est en cours de lecture — un accusé de réception n'a
 * pas à couper la parole.
 */
@Component({
  standalone: false,
  selector: 'app-toasts',
  template: `
    <div class="ds-toasts" aria-live="polite" aria-atomic="false">
      <div *ngFor="let toast of toastService.toasts()"
           class="ds-toast"
           [ngClass]="'ds-toast--' + toast.type"
           role="status">
        <span class="ds-toast__icon">
          <app-icon [name]="icone(toast)" [size]="18"></app-icon>
        </span>
        <div class="ds-toast__body">
          <div class="ds-toast__title">{{ toast.title }}</div>
          <div *ngIf="toast.text" class="ds-toast__text">{{ toast.text }}</div>
        </div>
        <button type="button"
                class="ds-alert__close"
                aria-label="Fermer la notification"
                (click)="toastService.fermer(toast.id)">
          <app-icon name="close" [size]="16"></app-icon>
        </button>
      </div>
    </div>
  `
})
export class ToastContainerComponent {

  constructor(public toastService: ToastService) { }

  icone(toast: Toast): IconName {
    switch (toast.type) {
      case 'success': return 'check-circle';
      case 'danger': return 'alert-circle';
      default: return 'info';
    }
  }
}
