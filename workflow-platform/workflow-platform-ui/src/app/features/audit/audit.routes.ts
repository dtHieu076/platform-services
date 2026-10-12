import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.audit.list',
      icon: 'auditLogs',
    },
    loadComponent: () => import('./audit-log-list/audit-log-list').then((m) => m.AuditLogList),
  },
];
