import { Component, Input } from '@angular/core';

/** Teinte de la jauge. La piste et le remplissage viennent de la même rampe. */
export type TeinteJauge = 'violet' | 'ambre' | 'vert' | 'rouge';

/**
 * Jauge circulaire : une part rapportée à un total.
 *
 * <p><b>Pourquoi cette forme.</b> Un ratio unique mesuré contre une limite se lit
 * dans une jauge, pas dans un graphique à plusieurs séries : il n'y a rien à
 * comparer, seulement une proportion à situer. L'anneau porte la proportion, le
 * chiffre au centre porte la valeur exacte — la couleur ne transporte jamais
 * l'information à elle seule.
 *
 * <p><b>Piste et remplissage sur la même rampe.</b> Le fond de l'anneau est un
 * palier clair de la teinte, le remplissage un palier foncé de la même teinte.
 * Deux couleurs sans lien donneraient l'impression de deux séries, alors qu'il
 * n'y en a qu'une.
 *
 * <p>L'extrémité du tracé est arrondie et le remplissage part du haut : le
 * regard suit la course dans le sens horaire, comme sur un cadran.
 */
@Component({
  standalone: false,
  selector: 'app-jauge',
  templateUrl: './jauge.component.html',
  styleUrls: ['./jauge.component.css']
})
export class JaugeComponent {

  /** Numérateur : la part mesurée. */
  @Input() valeur = 0;
  /** Dénominateur. Zéro affiche une jauge vide plutôt qu'une division impossible. */
  @Input() total = 0;
  @Input({ required: true }) libelle!: string;
  /** Ligne de contexte sous le libellé : dit ce que compte le ratio. */
  @Input() detail = '';
  @Input() teinte: TeinteJauge = 'violet';

  /** Rayon et circonférence du tracé, dans le repère 0–120 du SVG. */
  readonly rayon = 52;
  readonly circonference = 2 * Math.PI * 52;

  get pourcentage(): number {
    if (!this.total) {
      return 0;
    }
    return Math.min(100, Math.max(0, (this.valeur / this.total) * 100));
  }

  /** Pourcentage arrondi, celui qui est écrit au centre. */
  get pourcentageArrondi(): number {
    return Math.round(this.pourcentage);
  }

  /**
   * Longueur de tracé restant à masquer. `stroke-dashoffset` part de la
   * circonférence complète — anneau vide — et descend vers zéro.
   */
  get decalage(): number {
    return this.circonference * (1 - this.pourcentage / 100);
  }

  /**
   * Description lue par les technologies d'assistance.
   *
   * <p>Elle donne les nombres, pas seulement le pourcentage : « 3 sur 5 » est
   * plus utile que « 60 % » quand on ne voit pas le cadran.
   */
  get description(): string {
    if (!this.total) {
      return `${this.libelle} : aucune donnée`;
    }
    return `${this.libelle} : ${this.valeur} sur ${this.total}, soit ${this.pourcentageArrondi} %`;
  }
}
