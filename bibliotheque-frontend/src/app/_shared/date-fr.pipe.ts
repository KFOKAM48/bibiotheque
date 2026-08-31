import { Pipe, PipeTransform } from '@angular/core';

/**
 * Affiche une date d'emprunt.
 *
 * <p>Le backend sérialise les dates de `Borrow` en `dd-MM-yyyy` — c'est le
 * format posé par `@JsonFormat` sur l'entité, et le contrat que les tests
 * d'API figent. Ce n'est pas une date ISO : `DatePipe` ne sait pas la lire et
 * rendrait la chaîne brute, tirets compris.
 *
 * <p>Ce filtre se contente donc de la mettre en forme, sans jamais l'analyser :
 * une chaîne qu'il ne reconnaît pas est rendue telle quelle plutôt que
 * transformée en « Invalid Date ».
 */
@Pipe({ standalone: false, name: 'dateFr' })
export class DateFrPipe implements PipeTransform {

  private static readonly FORMAT = /^(\d{2})-(\d{2})-(\d{4})$/;

  transform(valeur: string | null | undefined, siVide = '—'): string {
    if (!valeur) {
      return siVide;
    }
    const parties = DateFrPipe.FORMAT.exec(valeur);
    if (!parties) {
      return valeur;
    }
    const [, jour, mois, annee] = parties;
    return `${jour}/${mois}/${annee}`;
  }
}
