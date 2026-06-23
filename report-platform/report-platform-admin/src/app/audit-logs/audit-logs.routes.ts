import { Routes } from '@angular/router';

export const auditLogsRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Security Audit Trail',
      icon: 'heroClipboardDocumentList',
      breadcrumbs: []
    },
    loadComponent: () =>
      import('./components/audit-logs.component')
        .then(m => m.AuditLogsComponent)
  }
];
