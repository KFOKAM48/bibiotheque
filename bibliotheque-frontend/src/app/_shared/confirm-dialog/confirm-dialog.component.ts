import {
  AfterViewChecked, Component, ElementRef, EventEmitter, HostListener,
  Input, Output, ViewChild
} from '@angular/core';
import { IconName } from '../icon/icon.component';

/**
 * Boîte de confirmation de l'application.
 *
 * <p>Elle remplace `window.confirm`, que la consigne proscrit : la boîte native
 * ne se met pas en forme, bloque tout le fil d'exécution du navigateur, et ne
 * peut afficher ni le libellé métier ni l'indicateur d'attente pendant que la
 * requête part.
 *
 * <p><b>Accessibilité.</b> Le dialogue annonce son rôle et son titre, prend le
 * focus à l'ouverture — sur le bouton d'annulation, jamais sur l'action
 * destructive, pour qu'une validation au clavier ne détruise rien par accident
 * — et le rend à l'élément d'origine à la fermeture. Échap et le clic sur le
 * fond annulent, sauf pendant l'envoi : interrompre l'affichage alors que la
 * requête est partie laisserait l'utilisateur sans réponse.
 */
@Component({
  standalone: false,
  selector: 'app-confirm-dialog',
  templateUrl: './confirm-dialog.component.html',
  styleUrls: ['./confirm-dialog.component.css']
})
export class ConfirmDialogComponent implements AfterViewChecked {

  @Input() open = false;
  @Input() title = 'Confirmer l\'action';
  @Input() message = '';
  @Input() confirmLabel = 'Confirmer';
  @Input() cancelLabel = 'Annuler';
  /** Teinte l'icône et le bouton de confirmation en rouge. */
  @Input() danger = false;
  /** Requête en cours : les deux boutons deviennent inertes. */
  @Input() busy = false;
  @Input() icon: IconName = 'alert-triangle';

  @Output() confirm = new EventEmitter<void>();
  @Output() cancel = new EventEmitter<void>();

  @ViewChild('boutonAnnuler') private boutonAnnuler?: ElementRef<HTMLButtonElement>;

  private focusRendu: HTMLElement | null = null;
  private focusPose = false;

  /**
   * Pose le focus une fois le dialogue réellement dans le DOM.
   *
   * <p>`ngOnChanges` serait trop tôt : `*ngIf` n'a pas encore créé la vue et le
   * bouton n'existe pas. Le drapeau évite de reposer le focus à chaque cycle de
   * détection, ce qui empêcherait l'utilisateur de tabuler.
   */
  ngAfterViewChecked(): void {
    if (this.open && !this.focusPose && this.boutonAnnuler) {
      this.focusRendu = document.activeElement as HTMLElement | null;
      this.boutonAnnuler.nativeElement.focus();
      this.focusPose = true;
    } else if (!this.open && this.focusPose) {
      this.focusPose = false;
      this.focusRendu?.focus();
      this.focusRendu = null;
    }
  }

  @HostListener('document:keydown.escape')
  surEchap(): void {
    if (this.open && !this.busy) {
      this.cancel.emit();
    }
  }

  /** Le clic ne compte que sur le fond lui-même, pas sur la boîte. */
  surClicFond(evenement: MouseEvent): void {
    if (evenement.target === evenement.currentTarget && !this.busy) {
      this.cancel.emit();
    }
  }
}
