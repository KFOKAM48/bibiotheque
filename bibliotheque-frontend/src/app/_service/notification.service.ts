import { Injectable } from '@angular/core';
import { Subject } from 'rxjs';

export interface Toast {
  id: number;
  message: string;
  type: 'success' | 'error';
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private toastsSubject = new Subject<Toast>();
  toasts$ = this.toastsSubject.asObservable();
  private nextId = 0;

  success(message: string): void {
    this.push(message, 'success');
  }

  error(message: string): void {
    this.push(message, 'error');
  }

  private push(message: string, type: 'success' | 'error'): void {
    this.toastsSubject.next({ id: this.nextId++, message, type });
  }
}
