import { provideZonelessChangeDetection } from '@angular/core';
import { platformBrowser } from '@angular/platform-browser';

import { AppModule } from './app/app.module';

/**
 * Demarrage de l'application, en mode « zoneless ».
 *
 * ---------------------------------------------------------------------------
 * POURQUOI ZONELESS, ET NON zone.js
 * ---------------------------------------------------------------------------
 * Les deux tentatives precedentes — `{ ngZone: 'zone.js' }` puis
 * `applicationProviders: [provideZoneChangeDetection()]` — partaient du principe
 * que zone.js fonctionnait et qu'il suffisait de le declarer a Angular. Ce
 * n'etait pas le cas.
 *
 * Mesure faite dans le navigateur, en chargeant le bundle `polyfills` SEUL,
 * sans Angular :
 *
 *     Zone            : function     <- le coeur de zone.js est bien charge
 *     XHR.send patche : false
 *     setTimeout      : false
 *     Promise patchee : false        <- aucun patch n'est applique
 *
 * Le coeur de la bibliotheque est la, mais aucune API du navigateur n'est
 * instrumentee. Or c'est precisement ce patch qui previent Angular qu'une
 * reponse HTTP est arrivee. Sans lui, `this.livres = data` dans un `subscribe()`
 * modifie bien le modele, mais rien ne demande de re-afficher : tous les ecrans
 * restent bloques sur leur indicateur de chargement, alors que les requetes
 * reussissent. C'est le symptome qui a ete constate.
 *
 * Declarer `provideZoneChangeDetection()` par-dessus un zone.js inerte ne
 * pouvait donc rien corriger. On acte la realite : l'application tourne sans
 * zone, ce qui est de toute facon le mode par defaut depuis Angular 21.
 *
 * ---------------------------------------------------------------------------
 * CE QUE CELA IMPOSE AU RESTE DU CODE
 * ---------------------------------------------------------------------------
 * Sans zone, Angular ne devine plus quand re-afficher : il faut le lui dire.
 * Les composants qui affectent un champ depuis un `subscribe()` passent leurs
 * flux par l'operateur `rafraichirLaVue()` (voir `_shared/rafraichir-la-vue.ts`),
 * qui appelle `ChangeDetectorRef.markForCheck()`.
 *
 * Les evenements du gabarit — clic, saisie, `ngModel` — declenchent le rendu
 * d'eux-memes : ils n'ont besoin de rien.
 */
platformBrowser()
  .bootstrapModule(AppModule, {
    applicationProviders: [provideZonelessChangeDetection()],
  })
  .catch(err => console.error(err));
