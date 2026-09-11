import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { NgForm } from '@angular/forms';
import { libelleRole, Role } from '../_model/role';
import { Users } from '../_model/users';

/**
 * Formulaire d'un compte, partagé par la création et la modification.
 *
 * <p><b>Le rôle était un champ de texte libre.</b> Les deux écrans faisaient
 * saisir « Admin » ou « User » à la main, et liaient directement
 * `user.role[0].roleName`. Deux conséquences : l'écran de création plantait au
 * rendu, `role` étant un tableau vide sur un `new Users()` — l'expression
 * évaluait `undefined.roleName` ; et la moindre faute de frappe partait au
 * serveur, qui refuse tout rôle inconnu. La liste déroulante s'alimente
 * désormais sur `GET /admin/roles` : les seules valeurs proposées sont celles
 * que le backend accepte.
 *
 * <p>Le mot de passe n'apparaît qu'à la création. La modification ne le touche
 * pas — le backend lui réserve sa propre route.
 */
@Component({
  standalone: false,
  selector: 'app-user-form',
  templateUrl: './user-form.component.html',
  styleUrls: ['./user-form.component.css']
})
export class UserFormComponent implements OnChanges {

  @Input() user: Users = new Users();
  @Input() roles: Role[] = [];
  /** `creation` ajoute le champ mot de passe ; `modification` l'omet. */
  @Input() mode: 'creation' | 'modification' = 'creation';
  @Input() envoiEnCours = false;
  @Input() rolesEnChargement = false;
  /** Message du serveur au dernier essai : affiché tel quel. */
  @Input() erreur: string | null = null;
  @Input() libelleSoumission = 'Enregistrer';

  @Output() soumettre = new EventEmitter<Users>();
  @Output() annuler = new EventEmitter<void>();

  /**
   * Rôle sélectionné, tenu à part du modèle.
   *
   * <p>Le serveur attend `role: [{ roleName }]`, une forme qui ne se lie pas
   * directement à un `<select>`. La conversion se fait à la soumission, en un
   * seul endroit.
   */
  roleSelectionne = '';

  soumis = false;

  ngOnChanges(changements: SimpleChanges): void {
    // Le compte arrive après coup en modification : on resynchronise la
    // sélection quand il change, sans écraser un choix déjà fait par
    // l'utilisateur sur le même compte.
    if (changements['user'] && this.user?.role?.length) {
      this.roleSelectionne = this.user.role[0].roleName;
    }
  }

  get estCreation(): boolean {
    return this.mode === 'creation';
  }

  libelle(roleName: string): string {
    return libelleRole(roleName);
  }

  surSoumission(formulaire: NgForm): void {
    this.soumis = true;

    if (formulaire.invalid || this.envoiEnCours) {
      return;
    }

    const role = this.roles.find(r => r.roleName === this.roleSelectionne);
    this.soumettre.emit({
      ...this.user,
      // `roleId` est transmis quand il est connu : c'est la clé qui prime côté
      // serveur, et elle reste juste même si un rôle venait à être renommé.
      role: role ? [role] : [{ roleId: undefined as unknown as number, roleName: this.roleSelectionne }],
    });
  }
}
