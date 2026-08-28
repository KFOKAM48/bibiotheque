import { Component, ElementRef, EventEmitter, OnInit, Input, Output, ViewChild } from '@angular/core';

/**
 * Fourni par bootstrap.bundle.min.js, déclaré dans les scripts d'angular.json.
 */
declare const bootstrap: any;

@Component({
  selector: 'app-confirm-modal',
  templateUrl: './confirm-modal.component.html',
  styleUrls: ['./confirm-modal.component.css']
})
export class ConfirmModalComponent implements OnInit {

  @Input() titre: string;
  @Input() message: string;
  @Input() libelleConfirmation = 'Confirmer';
  @Output() confirmer = new EventEmitter<void>();

  @ViewChild('modale') modale: ElementRef;

  private instance: any;

  constructor() { }

  ngOnInit(): void {
  }

  ouvrir() {
    if (!this.instance) {
      this.instance = new bootstrap.Modal(this.modale.nativeElement);
    }
    this.instance.show();
  }

  onConfirmer() {
    this.instance.hide();
    this.confirmer.emit();
  }

}
