import { Component, forwardRef, Input } from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

/**
 * Champ de mot de passe avec bascule d'affichage (l'« œil »).
 *
 * <p>Saisir un mot de passe à l'aveugle est la première cause d'échec de
 * connexion : l'utilisateur se trompe, ne le voit pas, et ne comprend le refus
 * qu'après coup. La bascule permet de vérifier ce qu'on a tapé sans quitter le
 * champ.
 *
 * <p><b>Pourquoi un ControlValueAccessor.</b> Le projet est en formulaires
 * template-driven : les écrans écrivent `[(ngModel)]`. Un composant qui
 * n'implémente pas cette interface ne serait pas reconnu par `ngModel` et
 * casserait la validation. En l'implémentant, le composant se comporte
 * exactement comme un `<input>` natif — `required`, `minlength` et l'état
 * `touched` posés sur la balise fonctionnent sans rien de particulier :
 *
 * <pre>
 *   &lt;app-password-input name="password" [(ngModel)]="user.password"
 *                       required minlength="4" #pwd="ngModel"&gt;
 * </pre>
 *
 * <p>Le champ revient toujours masqué après un changement de page : l'état
 * « révélé » ne vit que le temps de la saisie.
 */
@Component({
  standalone: false,
  selector: 'app-password-input',
  templateUrl: './password-input.component.html',
  styleUrls: ['./password-input.component.css'],
  providers: [{
    provide: NG_VALUE_ACCESSOR,
    useExisting: forwardRef(() => PasswordInputComponent),
    multi: true
  }]
})
export class PasswordInputComponent implements ControlValueAccessor {

  /** Identifiant de l'`<input>` interne, pour que le `<label>` du parent le vise. */
  @Input() inputId = 'password';
  @Input() placeholder = '';
  /**
   * `current-password` à la connexion, `new-password` à la création d'un
   * compte : c'est ce qui décide si le gestionnaire du navigateur propose de
   * remplir le champ ou d'en générer un nouveau.
   */
  @Input() autocomplete: 'current-password' | 'new-password' | 'off' = 'current-password';
  /** Passe la bordure en rouge. Le message, lui, est rendu par le parent. */
  @Input() invalid = false;

  visible = false;
  value = '';
  disabled = false;

  private auChangement: (valeur: string) => void = () => { };
  private auContact: () => void = () => { };

  basculer(): void {
    this.visible = !this.visible;
  }

  surSaisie(valeur: string): void {
    this.value = valeur;
    this.auChangement(valeur);
  }

  surPerteDeFocus(): void {
    this.auContact();
  }

  // --- ControlValueAccessor ------------------------------------------------

  writeValue(valeur: string | null): void {
    this.value = valeur ?? '';
  }

  registerOnChange(fn: (valeur: string) => void): void {
    this.auChangement = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.auContact = fn;
  }

  setDisabledState(desactive: boolean): void {
    this.disabled = desactive;
  }
}
