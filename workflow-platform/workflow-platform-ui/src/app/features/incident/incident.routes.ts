import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    data: {
      title: 'menu.incident.list',
      icon: 'incidents',
    },
    loadComponent: () =>
      import('./incident-list/component/incident-list.component').then((m) => m.IncidentListComponent),
  },
  {
    path: ':id',
    data: {
      title: 'menu.incident.detail',
      icon: 'incidents',
    },
    loadComponent: () =>
      import('./incident-detail/component/incident-detail.component').then((m) => m.IncidentDetailComponent),
  },
];
