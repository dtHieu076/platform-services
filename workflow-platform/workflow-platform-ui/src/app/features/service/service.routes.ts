import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./service-list/component/service-list.component').then(m => m.ServiceListComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./service-detail/component/service-detail.component').then(m => m.ServiceDetailComponent)
  }
];

