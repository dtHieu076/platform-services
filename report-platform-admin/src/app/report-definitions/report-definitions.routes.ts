import { Routes } from '@angular/router';

export const reportDefinitionsRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Definitions Engine',
      icon: 'heroDocumentText',
      breadcrumbs: [{ label: 'Report Manager' }]
    },
    loadComponent: () =>
      import('./components/report-definitions.component')
        .then(m => m.ReportDefinitionsComponent)
  }
];
