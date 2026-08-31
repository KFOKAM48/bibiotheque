import { Component, EventEmitter, Input, Output } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Books } from '../_model/books';

/**
 * Formulaire d'un livre, partagé par la création et la modification.
 *
 * <p>Les deux écrans posaient le même formulaire, à quelques libellés près.
 * Le mutualiser garantit que la validation reste identique des deux côtés —
 * c'était déjà l'origine d'un écart : le champ « nombre d'exemplaires » était
 * un `type="text"` sans la moindre contrainte, et un stock négatif partait au
 * serveur pour revenir en 400.
 *
 * <p>Composant de présentation : il n'injecte aucun service et ne décide de
 * rien. Il reçoit son état par `@Input`, émet une intention par `@Output`, et
 * laisse l'écran appelant faire l'appel HTTP.
 *
 * <p>Les règles reproduisent exactement celles de `BookRequest` côté serveur.
 * Le but n'est pas de remplacer la validation du backend — qui reste la seule
 * qui fasse foi — mais d'éviter l'aller-retour réseau pour une faute que l'on
 * peut signaler tout de suite, à côté du champ concerné.
 */
@Component({
  standalone: false,
  selector: 'app-book-form',
  templateUrl: './book-form.component.html',
  styleUrls: ['./book-form.component.css']
})
export class BookFormComponent {

  @Input() book: Books = new Books();
  @Input() envoiEnCours = false;
  /** Message du serveur au dernier essai : affiché tel quel. */
  @Input() erreur: string | null = null;
  @Input() libelleSoumission = 'Enregistrer';

  @Output() soumettre = new EventEmitter<Books>();
  @Output() annuler = new EventEmitter<void>();

  soumis = false;

  surSoumission(formulaire: NgForm): void {
    this.soumis = true;

    // La validation locale ne libère pas l'envoi : elle l'arrête avant qu'il
    // parte pour rien.
    if (formulaire.invalid || this.envoiEnCours) {
      return;
    }
    this.soumettre.emit(this.book);
  }
}
