import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.report.list',
      icon: 'reports',
    },
    loadComponent: () => import('./reports/reports').then((m) => m.Reports),
  },
];
