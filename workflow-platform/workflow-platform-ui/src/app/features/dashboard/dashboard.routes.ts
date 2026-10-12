import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.dashboard',
      icon: 'dashboard',
    },
    loadComponent: () => import('./dashboard/component/dashboard.component').then((m) => m.DashboardComponent),
  },
];
