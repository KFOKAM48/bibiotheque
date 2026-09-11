import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'danger' | 'info';

export interface Toast {
  id: number;
  type: ToastType;
  title: string;
  text?: string;
}

/**
 * Notifications éphémères.
 *
 * <p>Le projet n'avait aucun retour de succès : créer un livre ou rendre un
 * exemplaire faisait un `console.log` puis changeait de page, sans que rien ne
 * confirme à l'utilisateur que l'opération avait abouti. Le toast comble ce
 * trou.
 *
 * <p><b>Pourquoi un signal.</b> L'application tourne sans zone.js (voir
 * `main.ts`). La fermeture automatique passe par un `setTimeout`, qui ne
 * previent donc Angular de rien : une notification affichee serait restee a
 * l'ecran indefiniment. Un signal, lui, declenche le rendu de lui-meme des que
 * sa valeur change — c'est la reponse native d'Angular en mode zoneless.
 *
 * <p><b>Pourquoi pas une dépendance.</b> Le besoin tient en une file de
 * messages et une minuterie ; installer une bibliothèque de notifications pour
 * cela irait contre la consigne. Le service est volontairement minuscule et ne
 * remplace pas les messages d'erreur affichés en place : un refus métier
 * s'affiche à côté du formulaire concerné, là où l'utilisateur regarde, pas
 * dans un coin de l'écran d'où il disparaîtra.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {

  /** Durée d'affichage. Assez long pour être lu, assez court pour ne pas gêner. */
  private static readonly DUREE_MS = 4000;

  private compteur = 0;

  /** Lu par le gabarit sous la forme `toasts()`. */
  readonly toasts = signal<Toast[]>([]);

  succes(title: string, text?: string): void {
    this.ajouter('success', title, text);
  }

  erreur(title: string, text?: string): void {
    this.ajouter('danger', title, text);
  }

  info(title: string, text?: string): void {
    this.ajouter('info', title, text);
  }

  fermer(id: number): void {
    this.toasts.update(liste => liste.filter(t => t.id !== id));
  }

  private ajouter(type: ToastType, title: string, text?: string): void {
    const toast: Toast = { id: ++this.compteur, type, title, text };
    this.toasts.update(liste => [...liste, toast]);
    setTimeout(() => this.fermer(toast.id), ToastService.DUREE_MS);
  }
}
