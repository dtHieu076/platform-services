import { Routes } from '@angular/router';

export const tenantsRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Tenant Management',
      icon: 'heroShieldCheck',
      breadcrumbs: [{ label: 'System Governor' }]
    },
    loadComponent: () =>
      import('./components/tenants.component')
        .then(m => m.TenantsComponent)
  }
];
