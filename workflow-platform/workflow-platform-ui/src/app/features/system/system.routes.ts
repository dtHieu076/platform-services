import { Routes } from '@angular/router';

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
    path: 'webhooks',
    data: {
      title: 'menu.system.webhooks',
      icon: 'settings',
    },
    loadComponent: () => import('./webhook-list/webhook-list').then((m) => m.WebhookList),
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
