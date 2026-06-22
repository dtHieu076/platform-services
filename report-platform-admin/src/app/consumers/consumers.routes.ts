import { Routes } from '@angular/router';

export const consumersRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Report Consumers',
      icon: 'heroShieldCheck',
      breadcrumbs: [{ label: 'System Governor' }]
    },
    loadComponent: () =>
      import('./components/consumers.component')
        .then(m => m.ConsumersComponent)
  }
];
