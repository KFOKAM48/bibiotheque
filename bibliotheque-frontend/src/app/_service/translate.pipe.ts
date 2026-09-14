import { ChangeDetectorRef, OnDestroy, Pipe, PipeTransform } from '@angular/core';
import { Subscription } from 'rxjs';
import { LanguageService } from './language.service';

@Pipe({ name: 'translate', pure: false })
export class TranslatePipe implements PipeTransform, OnDestroy {
  private readonly languageSubscription: Subscription;

  constructor(private language: LanguageService, changeDetector: ChangeDetectorRef) {
    this.languageSubscription = this.language.languageChanges.subscribe(() =>
      changeDetector.markForCheck()
    );
  }

  transform(key: string): string { return this.language.translate(key); }

  ngOnDestroy(): void {
    this.languageSubscription.unsubscribe();
  }
}
