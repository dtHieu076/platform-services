import { Routes } from '@angular/router';

export const templatesRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Templates Base',
      icon: 'heroDocumentText',
      breadcrumbs: [{ label: 'Report Manager' }]
    },
    loadComponent: () =>
      import('./components/templates.component')
        .then(m => m.TemplatesComponent)
  }
];
