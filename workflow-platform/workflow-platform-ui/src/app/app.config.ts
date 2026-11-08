import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors, withInterceptorsFromDi } from '@angular/common/http';
import { provideAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState, provideStore } from '@ngrx/store';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { provideTranslateService } from '@ngx-translate/core';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';
import { API_BASE_PATH } from './core/http/api-base-path.token';
import { correlationIdInterceptor } from './core/interceptors/correlation-id.interceptor';
import { AuthEffects } from './features/audit/auth/store/auth.effect';
import { authReducer } from './features/audit/auth/store/auth.reducer';
import { DEFAULT_APP_ICONS } from './share/icon/icons.config';
import { APP_ICONS } from './share/icon/icons.token';
import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from './core/feature-flags/feature-flag.token';
import { tabHistoryFeatureKey, tabHistoryReducer } from './share/components/tab-history/store/tab-history.reducer';
import { TabHistoryEffects } from './share/components/tab-history/store/tab-history.effect';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideAnimations(),
    provideRouter(routes),

    // Cấu hình HTTP Client và Interceptors
    provideHttpClient(withInterceptors([correlationIdInterceptor, authInterceptor]), withInterceptorsFromDi()),

    // Cấu hình ngx-translate cho i18n
    provideTranslateService({
      fallbackLang: 'vi',
      lang: 'vi',
      loader: provideTranslateHttpLoader({
        resources: [
          {
            prefix: './assets/i18n/',
            suffix: '.json',
          },
          {
            prefix: './assets/i18n/features/process-definition/i18n/',
            suffix: '.json',
          },
        ],
      }),
    }),

    { provide: API_BASE_PATH, useValue: '' },
    { provide: APP_ICONS, useValue: DEFAULT_APP_ICONS },
    { provide: FEATURE_FLAGS, useValue: DEFAULT_FEATURE_FLAGS },

    // NgRx Store & Effects
    provideStore({
      auth: authReducer,
    }),
    provideEffects([AuthEffects]),

    provideState(tabHistoryFeatureKey, tabHistoryReducer),
    provideEffects(TabHistoryEffects),
  ],
};
