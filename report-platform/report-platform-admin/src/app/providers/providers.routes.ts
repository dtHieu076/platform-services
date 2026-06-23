import { Routes } from '@angular/router';

export const providersRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Data Providers',
      icon: 'heroShieldCheck',
      breadcrumbs: [{ label: 'System Governor' }]
    },
    loadComponent: () =>
      import('./components/providers.component')
        .then(m => m.ProvidersComponent)
  }
];
