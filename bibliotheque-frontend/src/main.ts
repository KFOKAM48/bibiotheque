import { provideZoneChangeDetection } from '@angular/core';
import { platformBrowser } from '@angular/platform-browser';

import { AppModule } from './app/app.module';

// Depuis Angular 21, une application demarre en "zoneless" par defaut : les
// affectations faites dans un `subscribe()` (`this.books = data`) ne declenchent
// alors aucune detection de changements, et les ecrans restent vides — alors que
// les appels HTTP, eux, reussissent bel et bien.
//
// L'option `{ ngZone: 'zone.js' }` qui figurait ici ne corrige rien en Angular 22 :
// elle ne fait plus partie des options de `bootstrapModule` et etait ignoree en
// silence. Symptome constate au navigateur : zone.js etait bien charge (Promise
// patche) mais ni `setTimeout`, ni `fetch`, ni `XMLHttpRequest.send` ne l'etaient,
// et aucun ecran de l'application ne se peuplait.
//
// La forme attendue pour une application a NgModule est `applicationProviders`,
// comme l'indique la documentation de `provideZoneChangeDetection`.
platformBrowser()
  .bootstrapModule(AppModule, {
    applicationProviders: [provideZoneChangeDetection()],
  })
  .catch(err => console.error(err));
