import { Injectable, Inject } from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { BehaviorSubject } from 'rxjs';

export type ThemeMode = 'light' | 'dark' | 'system';

@Injectable({
  providedIn: 'root'
})
export class ThemeService {

  private readonly STORAGE_KEY = 'theme-mode';
  private mediaQuery!: MediaQueryList;

  private themeModeSubject = new BehaviorSubject<ThemeMode>(this.getStoredMode());
  themeMode$ = this.themeModeSubject.asObservable();

  private isDarkSubject = new BehaviorSubject<boolean>(false);
  isDark$ = this.isDarkSubject.asObservable();

  constructor(@Inject(DOCUMENT) private document: Document) {
    this.mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');
    this.mediaQuery.addEventListener('change', () => {
      if (this.themeModeSubject.value === 'system') {
        this.applyTheme();
      }
    });

    // Apply initial theme immediately
    this.applyTheme();
  }

  get currentMode(): ThemeMode {
    return this.themeModeSubject.value;
  }

  get isDark(): boolean {
    return this.isDarkSubject.value;
  }

  setMode(mode: ThemeMode): void {
    localStorage.setItem(this.STORAGE_KEY, mode);
    this.themeModeSubject.next(mode);
    this.applyTheme();
  }

  private getStoredMode(): ThemeMode {
    const stored = localStorage.getItem(this.STORAGE_KEY);
    if (stored === 'light' || stored === 'dark' || stored === 'system') {
      return stored;
    }
    return 'system';
  }

  private applyTheme(): void {
    const mode = this.themeModeSubject.value;
    let isDark: boolean;

    if (mode === 'system') {
      isDark = this.mediaQuery.matches;
    } else {
      isDark = mode === 'dark';
    }

    this.isDarkSubject.next(isDark);

    const root = this.document.documentElement;
    if (isDark) {
      root.classList.add('dark');
      root.classList.remove('light');
    } else {
      root.classList.add('light');
      root.classList.remove('dark');
    }
  }
}
