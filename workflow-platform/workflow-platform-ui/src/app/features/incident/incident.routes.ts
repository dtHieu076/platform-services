import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./incident-list/component/incident-list.component').then(m => m.IncidentListComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./incident-detail/component/incident-detail.component').then(m => m.IncidentDetailComponent)
  }
];

