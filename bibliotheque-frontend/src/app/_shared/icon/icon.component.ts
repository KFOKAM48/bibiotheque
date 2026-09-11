import { Component, Input } from '@angular/core';

/** Noms d'icônes disponibles. Le typage évite les fautes de frappe silencieuses. */
export type IconName =
  | 'book' | 'library' | 'users' | 'user' | 'bookmark' | 'exchange'
  | 'dashboard' | 'search' | 'plus' | 'edit' | 'trash' | 'eye' | 'eye-off'
  | 'check' | 'check-circle' | 'alert-circle' | 'alert-triangle' | 'info'
  | 'close' | 'chevron-down' | 'menu' | 'login' | 'logout' | 'arrow-left'
  | 'refresh' | 'inbox' | 'shield' | 'clock' | 'copy' | 'filter' | 'lock';

/**
 * Jeu d'icônes de l'application, en SVG inline.
 *
 * <p><b>Pourquoi pas une bibliothèque.</b> Le projet n'en avait aucune. En
 * ajouter une ferait entrer une police complète ou un paquet de plusieurs
 * centaines d'icônes pour la trentaine réellement utilisée ici, alors que la
 * consigne demande de ne pas installer de dépendance sans nécessité. Le SVG
 * inline ne coûte aucune requête réseau, hérite de `currentColor` — donc de la
 * couleur du bouton ou du badge qui l'entoure — et se met à l'échelle sans
 * flou.
 *
 * <p>Toutes les icônes partagent la même grille 24×24 et la même épaisseur de
 * trait : c'est ce qui les fait lire comme une seule famille, et c'est
 * précisément ce que la consigne interdit de mélanger.
 *
 * <p>Une icône est décorative par défaut (`aria-hidden`) : le texte qui
 * l'accompagne porte le sens. Lorsqu'elle est seule — un bouton d'action —
 * c'est au bouton de porter l'`aria-label`.
 */
@Component({
  standalone: false,
  selector: 'app-icon',
  template: `
    <svg [attr.width]="size" [attr.height]="size" viewBox="0 0 24 24" fill="none"
         stroke="currentColor" [attr.stroke-width]="strokeWidth"
         stroke-linecap="round" stroke-linejoin="round"
         aria-hidden="true" focusable="false" class="ds-icon">
      <ng-container [ngSwitch]="name">

        <g *ngSwitchCase="'book'">
          <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/>
          <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>
        </g>

        <g *ngSwitchCase="'library'">
          <path d="M3 21V5a1 1 0 0 1 1-1h3a1 1 0 0 1 1 1v16"/>
          <path d="M8 21V7a1 1 0 0 1 1-1h3a1 1 0 0 1 1 1v14"/>
          <path d="m14.5 7.2 3-.8a1 1 0 0 1 1.2.7l3 11.6a1 1 0 0 1-.7 1.2l-3 .8"/>
          <path d="M2 21h20"/>
        </g>

        <g *ngSwitchCase="'users'">
          <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/>
          <circle cx="9" cy="7" r="4"/>
          <path d="M22 21v-2a4 4 0 0 0-3-3.87"/>
          <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
        </g>

        <g *ngSwitchCase="'user'">
          <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/>
          <circle cx="12" cy="7" r="4"/>
        </g>

        <g *ngSwitchCase="'bookmark'">
          <path d="M19 21l-7-5-7 5V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2z"/>
        </g>

        <g *ngSwitchCase="'exchange'">
          <path d="M17 2l4 4-4 4"/>
          <path d="M3 11V9a4 4 0 0 1 4-4h14"/>
          <path d="M7 22l-4-4 4-4"/>
          <path d="M21 13v2a4 4 0 0 1-4 4H3"/>
        </g>

        <g *ngSwitchCase="'dashboard'">
          <rect x="3" y="3" width="7" height="9" rx="1"/>
          <rect x="14" y="3" width="7" height="5" rx="1"/>
          <rect x="14" y="12" width="7" height="9" rx="1"/>
          <rect x="3" y="16" width="7" height="5" rx="1"/>
        </g>

        <g *ngSwitchCase="'search'">
          <circle cx="11" cy="11" r="7"/>
          <path d="m21 21-4.35-4.35"/>
        </g>

        <g *ngSwitchCase="'filter'">
          <path d="M22 3H2l8 9.46V19l4 2v-8.54z"/>
        </g>

        <g *ngSwitchCase="'plus'">
          <path d="M12 5v14"/>
          <path d="M5 12h14"/>
        </g>

        <g *ngSwitchCase="'edit'">
          <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
          <path d="M18.5 2.5a2.12 2.12 0 0 1 3 3L12 15l-4 1 1-4z"/>
        </g>

        <g *ngSwitchCase="'trash'">
          <path d="M3 6h18"/>
          <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/>
          <path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
          <path d="M10 11v6"/>
          <path d="M14 11v6"/>
        </g>

        <g *ngSwitchCase="'eye'">
          <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7z"/>
          <circle cx="12" cy="12" r="3"/>
        </g>

        <g *ngSwitchCase="'eye-off'">
          <path d="M9.9 4.24A9.1 9.1 0 0 1 12 4c6.5 0 10 7 10 7a17.6 17.6 0 0 1-2.55 3.6"/>
          <path d="M6.1 6.1A17.9 17.9 0 0 0 2 11s3.5 7 10 7a9 9 0 0 0 4.6-1.24"/>
          <path d="M14.12 14.12a3 3 0 1 1-4.24-4.24"/>
          <path d="m2 2 20 20"/>
        </g>

        <g *ngSwitchCase="'check'">
          <path d="M20 6 9 17l-5-5"/>
        </g>

        <g *ngSwitchCase="'check-circle'">
          <circle cx="12" cy="12" r="9"/>
          <path d="m8.5 12.5 2.5 2.5 4.5-5"/>
        </g>

        <g *ngSwitchCase="'alert-circle'">
          <circle cx="12" cy="12" r="9"/>
          <path d="M12 8v5"/>
          <path d="M12 16.5h.01"/>
        </g>

        <g *ngSwitchCase="'alert-triangle'">
          <path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
          <path d="M12 9v4"/>
          <path d="M12 17h.01"/>
        </g>

        <g *ngSwitchCase="'info'">
          <circle cx="12" cy="12" r="9"/>
          <path d="M12 16v-5"/>
          <path d="M12 7.5h.01"/>
        </g>

        <g *ngSwitchCase="'close'">
          <path d="M18 6 6 18"/>
          <path d="m6 6 12 12"/>
        </g>

        <g *ngSwitchCase="'chevron-down'">
          <path d="m6 9 6 6 6-6"/>
        </g>

        <g *ngSwitchCase="'menu'">
          <path d="M3 6h18"/>
          <path d="M3 12h18"/>
          <path d="M3 18h18"/>
        </g>

        <g *ngSwitchCase="'login'">
          <path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/>
          <path d="m10 17 5-5-5-5"/>
          <path d="M15 12H3"/>
        </g>

        <g *ngSwitchCase="'logout'">
          <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
          <path d="m16 17 5-5-5-5"/>
          <path d="M21 12H9"/>
        </g>

        <g *ngSwitchCase="'arrow-left'">
          <path d="M19 12H5"/>
          <path d="m12 19-7-7 7-7"/>
        </g>

        <g *ngSwitchCase="'refresh'">
          <path d="M21 12a9 9 0 1 1-2.64-6.36"/>
          <path d="M21 3v6h-6"/>
        </g>

        <g *ngSwitchCase="'inbox'">
          <path d="M22 12h-6l-2 3h-4l-2-3H2"/>
          <path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/>
        </g>

        <g *ngSwitchCase="'shield'">
          <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          <path d="M9.5 12.5 11 14l3.5-3.5"/>
        </g>

        <g *ngSwitchCase="'lock'">
          <rect x="4" y="10" width="16" height="11" rx="2"/>
          <path d="M8 10V7a4 4 0 0 1 8 0v3"/>
        </g>

        <g *ngSwitchCase="'clock'">
          <circle cx="12" cy="12" r="9"/>
          <path d="M12 7v5l3 2"/>
        </g>

        <g *ngSwitchCase="'copy'">
          <rect x="9" y="9" width="12" height="12" rx="2"/>
          <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
        </g>

      </ng-container>
    </svg>
  `,
  styles: [`
    :host { display: inline-flex; line-height: 0; }
    .ds-icon { display: block; }
  `]
})
export class IconComponent {
  @Input({ required: true }) name!: IconName;
  /** Côté du carré, en pixels. 18 convient au corps de texte et aux boutons. */
  @Input() size = 18;
  @Input() strokeWidth = 2;
}
