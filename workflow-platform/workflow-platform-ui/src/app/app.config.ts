import { ApplicationConfig, importProvidersFrom, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import { ApiModule, Configuration } from './core/api';
import { provideHttpClient } from '@angular/common/http';
import { DEFAULT_APP_ICONS } from './share/icon/icons.config';
import { APP_ICONS } from './share/icon/icons.token';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(),
    { provide: APP_ICONS, useValue: DEFAULT_APP_ICONS },
    importProvidersFrom(
      ApiModule.forRoot(() => {
        return new Configuration({
          basePath: 'http://localhost:8080', // Địa chỉ Backend Spring Boot của bạn
        });
      })
    )
  ]
};
