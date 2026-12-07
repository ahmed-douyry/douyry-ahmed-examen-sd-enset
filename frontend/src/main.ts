import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

registerLocaleData(localeFr, 'fr-MA');

bootstrapApplication(App, appConfig)
  .catch((error: unknown) => console.error('Échec du démarrage du frontend', error));
