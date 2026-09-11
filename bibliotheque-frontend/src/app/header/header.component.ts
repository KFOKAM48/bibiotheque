import { Component, HostListener } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs/operators';
import { IconName } from '../_shared/icon/icon.component';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

/** Une entrée de navigation, et le rôle qui y donne accès. */
interface Lien {
  chemin: string;
  libelle: string;
  icone: IconName;
  roles: string[];
  /** Vrai pour la racine : sans quoi elle resterait active sur toutes les routes. */
  exact?: boolean;
}

/**
 * Barre de navigation flottante.
 *
 * <p><b>Le menu mobile ne fonctionnait pas.</b> L'ancienne barre reposait sur
 * le composant `collapse` de Bootstrap, piloté par son JavaScript — or
 * `angular.json` ne charge aucun script (`"scripts": []`). Le bouton
 * hamburger était donc inerte : sous 992 px, aucune entrée de navigation
 * n'était atteignable. L'ouverture est désormais gérée par Angular, sans
 * dépendance au JavaScript de Bootstrap.
 *
 * <p>La navigation ne liste que les écrans de consultation. Créer un livre ou
 * un adhérent part de l'écran qui les liste, là où le besoin naît, plutôt que
 * d'occuper une entrée permanente : les routes correspondantes sont inchangées.
 */
@Component({
  standalone: false,
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.css']
})
export class HeaderComponent {

  /** Ordre d'affichage de la navigation, du plus général au plus spécifique. */
  readonly liens: Lien[] = [
    { chemin: '/',             libelle: 'Tableau de bord', icone: 'dashboard', roles: ['Admin', 'User'], exact: true },
    { chemin: '/books',        libelle: 'Livres',          icone: 'library',   roles: ['Admin'] },
    { chemin: '/users',        libelle: 'Adhérents',       icone: 'users',     roles: ['Admin'] },
    // Les deux roles y accedent, mais pas au meme contenu : le bibliothecaire
    // voit toutes les reservations, l'adherent uniquement les siennes (RS-05).
    { chemin: '/reservations', libelle: 'Réservations',    icone: 'bookmark',  roles: ['Admin', 'User'] },
    { chemin: '/borrow-book',  libelle: 'Emprunter',       icone: 'book',      roles: ['User'] },
    { chemin: '/return-book',  libelle: 'Mes emprunts',    icone: 'exchange',  roles: ['User'] },
  ];

  menuOuvert = false;

  constructor(
    private userAuthService: UserAuthService,
    private router: Router,
    public userService: UsersService,
  ) {
    // Un changement de route referme le tiroir : sans cela, il resterait ouvert
    // par-dessus la page qui vient de s'afficher.
    this.router.events
      .pipe(filter(evenement => evenement instanceof NavigationEnd))
      .subscribe(() => this.menuOuvert = false);
  }

  /**
   * Accesseur plutôt qu'initialiseur de champ, pour deux raisons :
   *  - avec la cible ES2022, les initialiseurs sont évalués avant l'affectation
   *    des paramètres du constructeur (`this.userAuthService` n'existe pas
   *    encore) ;
   *  - l'en-tête n'est construit qu'une fois, au démarrage : un champ figé
   *    resterait vide après la connexion.
   */
  get nom(): string | null {
    return this.userAuthService.getName();
  }

  /** Rôle affiché à côté du nom. Le premier suffit : un compte n'en porte qu'un ici. */
  get role(): string | null {
    const roles = this.userAuthService.getRoles() as unknown as { roleName: string }[] | null;
    return roles?.length ? roles[0].roleName : null;
  }

  /** Initiales, pour la pastille d'avatar. */
  get initiales(): string {
    const nom = this.nom;
    if (!nom) {
      return '?';
    }
    return nom.trim().split(/\s+/).slice(0, 2).map(mot => mot[0]).join('').toUpperCase();
  }

  get liensVisibles(): Lien[] {
    if (!this.estConnecte) {
      return [];
    }
    return this.liens.filter(lien => this.userService.roleMatch(lien.roles));
  }

  get estConnecte(): boolean {
    return !!this.userAuthService.isLoggedIn();
  }

  basculerMenu(): void {
    this.menuOuvert = !this.menuOuvert;
  }

  /** Échap referme le tiroir : le geste attendu de tout panneau superposé. */
  @HostListener('document:keydown.escape')
  surEchap(): void {
    this.menuOuvert = false;
  }

  deconnexion(): void {
    this.userAuthService.clear();
    this.menuOuvert = false;
    this.router.navigate(['/login']);
  }
}
