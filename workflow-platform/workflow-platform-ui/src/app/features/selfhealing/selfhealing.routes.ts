import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { AgentSessionEffects } from './failure-detail/store/agent-session.effect';
import { agentSessionReducer } from './failure-detail/store/agent-session.reducer';
import { SelfhealingAnalyticsEffects } from './analytics/store/selfhealing-analytics.effect';
import { selfhealingAnalyticsReducer } from './analytics/store/selfhealing-analytics.reducer';
import { ErrorCatalogEffects } from './error-catalog/store/error-catalog.effect';
import { errorCatalogReducer } from './error-catalog/store/error-catalog.reducer';
import { FailureDetailEffects } from './failure-detail/store/failure-detail.effect';
import { failureDetailReducer } from './failure-detail/store/failure-detail.reducer';
import { FailureInboxEffects } from './failure-inbox/store/failure-inbox.effect';
import { failureInboxReducer } from './failure-inbox/store/failure-inbox.reducer';
import { ProcessMapEffects } from './process-map/store/process-map.effect';
import { processMapReducer } from './process-map/store/process-map.reducer';
import { selfhealingFeatureGuard } from './guards/selfhealing-feature.guard';
import { selfhealingRoleGuard } from './guards/selfhealing-role.guard';
import { performanceInsightReducer } from './performance-insight/store/performance-insight.reducer';
import { PerformanceInsightEffects } from './performance-insight/store/performance-insight.effect';

export const routes: Routes = [
  {
    path: '',
    canActivate: [selfhealingFeatureGuard],
    children: [
      // 1. Failure inbox
      {
        path: '',
        pathMatch: 'full',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.failures', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [provideState('failureInbox', failureInboxReducer), provideEffects(FailureInboxEffects)],
        loadComponent: () =>
          import('./failure-inbox/component/failure-inbox.component').then((m) => m.FailureInboxComponent),
      },

      {
        path: 'approvals',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.approvals', icon: 'selfhealing', selfhealingRole: 'approve' },
        loadComponent: () =>
          import('./approvals/component/approvals-list.component').then((m) => m.ApprovalsListComponent),
      },

      // Performance Insights — Inbox
      {
        path: 'performance-insights',
        pathMatch: 'full',
        canActivate: [selfhealingRoleGuard],
        data: {
          title: 'menu.selfhealing.performanceInsights',
          icon: 'selfhealing',
          selfhealingRole: 'view',
        },
        providers: [
          provideState('performanceInsight', performanceInsightReducer),
          provideEffects(PerformanceInsightEffects),
        ],
        loadComponent: () =>
          import('./performance-insight/component/performance-insight-inbox.component').then(
            (m) => m.PerformanceInsightInboxComponent,
          ),
      },

      // Performance Insights — Detail
      {
        path: 'performance-insights/:id',
        canActivate: [selfhealingRoleGuard],
        data: {
          title: 'menu.selfhealing.performanceInsightDetail',
          icon: 'selfhealing',
          selfhealingRole: 'view',
        },
        providers: [
          provideState('performanceInsight', performanceInsightReducer),
          provideEffects(PerformanceInsightEffects),
        ],
        loadComponent: () =>
          import('./performance-insight/component/performance-insight-detail.component').then(
            (m) => m.PerformanceInsightDetailComponent,
          ),
      },

      // 2. Catalog
      {
        path: 'catalog',
        pathMatch: 'full',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.catalog', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [provideState('errorCatalog', errorCatalogReducer), provideEffects(ErrorCatalogEffects)],
        loadComponent: () =>
          import('./error-catalog/component/error-catalog-list.component').then((m) => m.ErrorCatalogListComponent),
      },
      {
        path: 'catalog/suggestions',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.catalogSuggestions', icon: 'selfhealing', selfhealingRole: 'approve' },
        providers: [provideState('errorCatalog', errorCatalogReducer), provideEffects(ErrorCatalogEffects)],
        loadComponent: () =>
          import('./error-catalog/component/catalog-suggestion-queue.component').then(
            (m) => m.CatalogSuggestionQueueComponent,
          ),
      },
      {
        path: 'catalog/match-tester',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.catalogMatchTester', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [provideState('errorCatalog', errorCatalogReducer), provideEffects(ErrorCatalogEffects)],
        loadComponent: () =>
          import('./error-catalog/component/catalog-match-tester.component').then((m) => m.CatalogMatchTesterComponent),
      },
      {
        path: 'catalog/:id',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.catalogDetail', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [provideState('errorCatalog', errorCatalogReducer), provideEffects(ErrorCatalogEffects)],
        loadComponent: () =>
          import('./error-catalog/component/error-catalog-detail.component').then((m) => m.ErrorCatalogDetailComponent),
      },

      // 3. Process Map
      {
        path: 'process-map',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.processMap', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [provideState('processMap', processMapReducer), provideEffects(ProcessMapEffects)],
        loadComponent: () => import('./process-map/component/process-map.component').then((m) => m.ProcessMapComponent),
      },

      // 4. Analytics
      {
        path: 'analytics',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.analytics', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [
          provideState('selfhealingAnalytics', selfhealingAnalyticsReducer),
          provideEffects(SelfhealingAnalyticsEffects),
        ],
        loadComponent: () =>
          import('./analytics/component/selfhealing-analytics.component').then((m) => m.SelfhealingAnalyticsComponent),
      },

      // 5. Config
      {
        path: 'config',
        redirectTo: '/settings/selfhealing',
        pathMatch: 'full',
      },

      // 6. Failure detail — MUST BE LAST
      {
        path: ':id',
        canActivate: [selfhealingRoleGuard],
        data: { title: 'menu.selfhealing.failureDetail', icon: 'selfhealing', selfhealingRole: 'view' },
        providers: [
          provideState('failureDetail', failureDetailReducer),
          provideEffects(FailureDetailEffects),
          provideState('agentSession', agentSessionReducer),
          provideEffects(AgentSessionEffects),
        ],
        loadComponent: () =>
          import('./failure-detail/component/failure-detail.component').then((m) => m.FailureDetailComponent),
      },
    ],
  },
];
