import { Component, EventEmitter, Input, Output } from '@angular/core';
import { ThemeMode, ThemeService } from '../../_service/theme.service';
import { scaleAnimation } from '../../_animations/route.animation';

@Component({
  selector: 'app-theme-modal',
  templateUrl: './theme-modal.component.html',
  styleUrls: ['./theme-modal.component.css'],
  animations: [scaleAnimation]
})
export class ThemeModalComponent {

  @Input() isOpen = false;
  @Output() close = new EventEmitter<void>();

  currentMode: ThemeMode;

  constructor(private themeService: ThemeService) {
    this.currentMode = this.themeService.currentMode;
  }

  selectMode(mode: ThemeMode): void {
    this.currentMode = mode;
    this.themeService.setMode(mode);
  }

  onClose(): void {
    this.close.emit();
  }

  onBackdropClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('modal-backdrop-custom')) {
      this.onClose();
    }
  }
}
