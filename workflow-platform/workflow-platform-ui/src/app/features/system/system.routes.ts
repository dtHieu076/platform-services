import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { SelfhealingConfigEffects } from '../selfhealing/config/store/selfhealing-config.effect';
import { selfhealingConfigReducer } from '../selfhealing/config/store/selfhealing-config.reducer';
import { selfhealingFeatureGuard } from '../selfhealing/guards/selfhealing-feature.guard';
import { selfhealingRoleGuard } from '../selfhealing/guards/selfhealing-role.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'system-settings',
    pathMatch: 'full',
  },
  {
    path: 'system-settings',
    data: {
      title: 'menu.system.settings',
      icon: 'settings',
    },
    loadComponent: () => import('./system-settings/component/system-settings').then((m) => m.SystemSettings),
  },
  {
    path: 'system-logs',
    data: {
      title: 'menu.system.logs',
      icon: 'settings',
    },
    loadComponent: () => import('./system-logs/system-logs').then((m) => m.SystemLogs),
  },
  {
    path: 'auth-settings',
    data: {
      title: 'menu.system.auth',
      icon: 'settings',
    },
    loadComponent: () => import('./auth-settings/auth-settings').then((m) => m.AuthSettings),
  },
  {
    path: 'alerting-settings',
    data: {
      title: 'menu.system.alerting',
      icon: 'settings',
    },
    loadComponent: () => import('./alerting-settings/alerting-settings').then((m) => m.AlertingSettings),
  },
  {
    path: 'selfhealing',
    canActivate: [selfhealingFeatureGuard, selfhealingRoleGuard],
    data: {
      title: 'menu.selfhealing.config',
      icon: 'settings',
      selfhealingRole: 'system-admin',
    },
    providers: [provideState('selfhealingConfig', selfhealingConfigReducer), provideEffects(SelfhealingConfigEffects)],
    loadComponent: () =>
      import('../selfhealing/config/component/selfhealing-config.component').then((m) => m.SelfhealingConfigComponent),
  },
  {
    path: 'webhooks',
    redirectTo: '/outbound-webhooks',
    pathMatch: 'full',
  },
  {
    path: 'environments',
    data: {
      title: 'menu.system.environments',
      icon: 'settings',
    },
    loadComponent: () =>
      import('./environment/component/environment-list/environment-list.component').then(
        (m) => m.EnvironmentListComponent,
      ),
  },
];
