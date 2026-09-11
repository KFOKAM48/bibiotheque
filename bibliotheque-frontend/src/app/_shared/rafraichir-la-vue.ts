import { ChangeDetectorRef } from '@angular/core';
import { MonoTypeOperatorFunction } from 'rxjs';
import { tap } from 'rxjs/operators';

/**
 * Demande a Angular de re-afficher la vue quand le flux produit quelque chose.
 *
 * <p>L'application tourne sans zone.js (voir l'explication en tete de
 * `main.ts`). Angular n'est donc plus prevenu automatiquement qu'une reponse
 * HTTP est arrivee : une affectation faite dans un `subscribe()` modifie le
 * modele sans que rien ne redessine l'ecran. C'est ce qui figeait toutes les
 * pages sur leur indicateur de chargement.
 *
 * <p>Cet operateur est le point unique ou la notification est faite. Il se pose
 * juste avant `subscribe`, et couvre les trois issues d'un flux — une valeur,
 * une erreur, la fin :
 *
 * <pre>
 *   this.service.lister()
 *       .pipe(rafraichirLaVue(this.cd))
 *       .subscribe({ next: ..., error: ... });
 * </pre>
 *
 * <p><b>L'ordre est sans importance.</b> `tap` s'execute avant le `subscribe`
 * de l'appelant, donc `markForCheck()` est appele avant l'affectation. Cela ne
 * pose pas de probleme : `markForCheck()` ne redessine rien sur-le-champ, il
 * signale au planificateur qu'un rendu est du. Celui-ci intervient une fois la
 * pile d'appels videe, quand le champ a deja sa nouvelle valeur.
 *
 * <p>Rien de tout cela n'est necessaire pour les evenements du gabarit — clic,
 * saisie, `ngModel` : Angular les intercepte lui-meme et declenche le rendu.
 */
export function rafraichirLaVue<T>(cd: ChangeDetectorRef): MonoTypeOperatorFunction<T> {
  return source => source.pipe(tap({
    next: () => cd.markForCheck(),
    error: () => cd.markForCheck(),
    complete: () => cd.markForCheck(),
  }));
}
