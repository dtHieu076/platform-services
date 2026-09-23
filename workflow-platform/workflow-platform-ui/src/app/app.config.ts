import {
    ApplicationConfig,
    inject,
    provideAppInitializer,
    provideBrowserGlobalErrorListeners
} from '@angular/core';
import {
    provideHttpClient,
    withInterceptors,
    withInterceptorsFromDi
} from '@angular/common/http';
import { provideAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideStore, Store } from '@ngrx/store';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { provideTranslateService } from '@ngx-translate/core';
import { firstValueFrom, tap } from 'rxjs';

import { routes } from './app.routes';
import { authInterceptor } from './core/auth/auth.interceptor';
import { AuthSessionCoordinatorService } from './core/auth/auth-session-coordinator.service';
import { API_BASE_PATH } from './core/http/api-base-path.token';
import { correlationIdInterceptor } from './core/interceptors/correlation-id.interceptor';
import { AuthActions } from './features/auth/store/auth.action';
import { AuthEffects } from './features/auth/store/auth.effect';
import { authReducer } from './features/auth/store/auth.reducer';
import { DEFAULT_APP_ICONS } from './share/icon/icons.config';
import { APP_ICONS } from './share/icon/icons.token';

/**
 * Cấu hình ứng dụng Angular (ApplicationConfig).
 * Sử dụng async initializer để khôi phục phiên làm việc trước khi ứng dụng render.
 */
export const appConfig: ApplicationConfig = {
    providers: [
        provideAppInitializer(() => {
            const coordinator = inject(AuthSessionCoordinatorService);
            const store = inject(Store);

            return firstValueFrom(
                coordinator.restoreSession().pipe(
                    tap(snapshot => {
                        if (snapshot) {
                            store.dispatch(
                                AuthActions.restoreSessionSuccess({
                                    currentUser: snapshot.currentUser,
                                    accessTokenExpiresAt: snapshot.accessTokenExpiresAt
                                })
                            );
                            return;
                        }

                        store.dispatch(
                            AuthActions.restoreSessionFailure({
                                error: null
                            })
                        );
                    })
                )
            );
        }),

        provideBrowserGlobalErrorListeners(),
        provideAnimations(),
        provideRouter(routes),

        // Cấu hình HTTP Client và Interceptors
        provideHttpClient(
            withInterceptors([
                correlationIdInterceptor,
                authInterceptor
            ]),
            withInterceptorsFromDi()
        ),

        // Cấu hình ngx-translate cho i18n
        provideTranslateService({
            fallbackLang: 'vi',
            lang: 'vi',
            loader: provideTranslateHttpLoader({
                resources: [
                    {
                        prefix: './assets/i18n/',
                        suffix: '.json'
                    },
                    {
                        prefix: './assets/i18n/features/process-definition/i18n/',
                        suffix: '.json'
                    }
                ]
            })
        }),

        {
            provide: API_BASE_PATH,
            useValue: ''
        },
        {
            provide: APP_ICONS,
            useValue: DEFAULT_APP_ICONS
        },

        // NgRx Store & Effects
        provideStore({
            auth: authReducer
        }),
        provideEffects([
            AuthEffects
        ])
    ]
};