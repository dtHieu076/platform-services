import { Routes } from '@angular/router';

export const dashboardRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Dashboard',
      icon: 'heroHome',
      breadcrumbs: []
    },
    loadComponent: () =>
      import('./components/dashboard.component')
        .then(m => m.DashboardComponent)
  }
];
