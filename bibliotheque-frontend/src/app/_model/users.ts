import { Role } from './role';

/**
 * Un compte, tel que l'API le publie et l'attend.
 *
 * `password` n'apparait plus dans aucune reponse du backend : il ne sert qu'a
 * l'aller, lors de la creation. Les valeurs par defaut evitent l'ecueil des
 * formulaires template-driven, ou `[(ngModel)]="user.role[0].roleName"` sur un
 * tableau non initialise faisait planter l'ecran d'inscription au rendu.
 */
export class Users {
  userId!: number;
  username = '';
  name = '';
  password = '';
  role: Role[] = [];
}
