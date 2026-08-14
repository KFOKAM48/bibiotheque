import { platformBrowser } from '@angular/platform-browser';

import { AppModule } from './app/app.module';

// `ngZone: 'zone.js'` est explicite et indispensable : depuis Angular 21, une
// application démarre en "zoneless" par défaut. Sans zone.js, les affectations
// faites dans un `subscribe()` (`this.books = data`) ne déclenchent aucune
// détection de changements et les écrans restent vides — alors que les appels
// HTTP, eux, réussissent. Cette option prime sur provideZoneChangeDetection().
platformBrowser().bootstrapModule(AppModule, { ngZone: 'zone.js' })
  .catch(err => console.error(err));
