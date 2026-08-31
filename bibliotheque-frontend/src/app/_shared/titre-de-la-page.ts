import { Injectable } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';

/**
 * Titre de l'onglet du navigateur, compose a chaque navigation.
 *
 * <p>L'application affichait « BibliothequeFrontend » sur toutes ses pages :
 * le titre par defaut du gabarit du CLI, jamais repris. Avec plusieurs onglets
 * ouverts, rien ne permettait de retrouver le bon.
 *
 * <p>Chaque route porte desormais son `title` (voir `app-routing.module.ts`) et
 * cette strategie l'assemble avec le nom de l'application :
 *
 * <pre>
 *   Catalogue · Bibliothèque
 *   Réservations · Bibliothèque
 * </pre>
 *
 * <p>Le nom de l'application vient en second : les premiers caracteres sont les
 * seuls lisibles sur un onglet retreci, autant y mettre ce qui distingue la
 * page. Une route sans titre retombe sur le nom seul.
 */
@Injectable({ providedIn: 'root' })
export class TitreDeLaPage extends TitleStrategy {

  private static readonly APPLICATION = 'Bibliothèque';

  constructor(private readonly title: Title) {
    super();
  }

  override updateTitle(etat: RouterStateSnapshot): void {
    const titre = this.buildTitle(etat);
    this.title.setTitle(titre ? `${titre} · ${TitreDeLaPage.APPLICATION}` : TitreDeLaPage.APPLICATION);
  }
}
