// app.config.ts
import { ApplicationConfig, provideBrowserGlobalErrorListeners, isDevMode } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideStore } from '@ngrx/store';
import { provideEffects } from '@ngrx/effects';
import { provideTransloco } from '@jsverse/transloco';

import { routes } from './app.routes';
import { authInterceptor } from './shared/interceptors/auth.interceptor';
import { mockApiInterceptor } from './shared/interceptors/mock-api.interceptor';
import { TranslocoHttpLoader } from './transloco-loader';

// Feature Reducers & Effects configuration
import { authFeature } from './auth/store/auth.reducer';
import { AuthEffects } from './auth/store/auth.effects';

import { dashboardFeature } from './dashboard/store/dashboard.reducer';
import { DashboardEffects } from './dashboard/store/dashboard.effects';

import { tenantsFeature } from './tenants/store/tenants.reducer';
import { TenantsEffects } from './tenants/store/tenants.effects';

import { providersFeature } from './providers/store/providers.reducer';
import { ProvidersEffects } from './providers/store/providers.effects';

import { consumersFeature } from './consumers/store/consumers.reducer';
import { ConsumersEffects } from './consumers/store/consumers.effects';

import { templatesFeature } from './templates/store/templates.reducer';
import { TemplatesEffects } from './templates/store/templates.effects';

import { reportDefinitionsFeature } from './report-definitions/store/report-definitions.reducer';
import { ReportDefinitionsEffects } from './report-definitions/store/report-definitions.effects';

import { jobsFeature } from './jobs/store/jobs.reducer';
import { JobsEffects } from './jobs/store/jobs.effects';

import { deadLettersFeature } from './dead-letters/store/dead-letters.reducer';
import { DeadLettersEffects } from './dead-letters/store/dead-letters.effects';

import { sharePermissionsFeature } from './share-permissions/store/share-permissions.reducer';
import { SharePermissionsEffects } from './share-permissions/store/share-permissions.effects';

import { auditLogsFeature } from './audit-logs/store/audit-logs.reducer';
import { AuditLogsEffects } from './audit-logs/store/audit-logs.effects';

// Tab History module state and effects
import { tabHistoryReducer } from './shared/components/tab-history/store/tab-history.reducer';
import { TabHistoryEffects } from './shared/components/tab-history/store/tab-history.effects';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),

    // Chaining both standard Auth JWT Injector and Stateful Mock API Interceptor
    provideHttpClient(
      withInterceptors([authInterceptor])
    ),
    // provideHttpClient(
    //   withInterceptors([authInterceptor, mockApiInterceptor])
    // ),

    provideStore({
      [authFeature.name]: authFeature.reducer,
      [dashboardFeature.name]: dashboardFeature.reducer,
      [tenantsFeature.name]: tenantsFeature.reducer,
      [providersFeature.name]: providersFeature.reducer,
      [consumersFeature.name]: consumersFeature.reducer,
      [templatesFeature.name]: templatesFeature.reducer,
      [reportDefinitionsFeature.name]: reportDefinitionsFeature.reducer,
      [jobsFeature.name]: jobsFeature.reducer,
      [deadLettersFeature.name]: deadLettersFeature.reducer,
      [sharePermissionsFeature.name]: sharePermissionsFeature.reducer,
      [auditLogsFeature.name]: auditLogsFeature.reducer,
      tabHistory: tabHistoryReducer
    }),

    provideEffects([
      AuthEffects,
      DashboardEffects,
      TenantsEffects,
      ProvidersEffects,
      ConsumersEffects,
      TemplatesEffects,
      ReportDefinitionsEffects,
      JobsEffects,
      DeadLettersEffects,
      SharePermissionsEffects,
      AuditLogsEffects,
      TabHistoryEffects
    ]),

    provideTransloco({
      config: {
        availableLangs: ['vi', 'en'],
        defaultLang: 'vi',
        fallbackLang: 'vi',
        reRenderOnLangChange: true,
        prodMode: !isDevMode()
      },
      loader: TranslocoHttpLoader
    })
  ]
};
