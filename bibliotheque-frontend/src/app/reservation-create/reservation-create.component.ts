import { Component, Input, Output, EventEmitter } from '@angular/core';
import { Books } from '../_model/books';
import { Users } from '../_model/users';
import { ReservationRequest } from '../_model/reservation-request';
import { TranslationService } from '../_service/translation.service';

@Component({
  selector: 'app-reservation-create',
  templateUrl: './reservation-create.component.html',
  styleUrls: ['./reservation-create.component.css']
})
export class ReservationCreateComponent {

  constructor(public translate: TranslationService) {}

  @Input() books: Books[] = [];
  @Input() users: Users[] = [];
  @Input() error: string | null = null;

  @Output() create = new EventEmitter<ReservationRequest>();

  livreId: number | null = null;
  adherentId: number | null = null;

  get canSubmit(): boolean {
    return this.livreId !== null && this.adherentId !== null;
  }

  onSubmit(): void {
    if (this.canSubmit) {
      this.create.emit({
        livreId: this.livreId!,
        adherentId: this.adherentId!
      });
    }
  }
}
