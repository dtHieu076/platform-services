import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./process-instance-list/component/process-instance-list.component').then(m => m.ProcessInstanceListComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./process-instance-detail/component/process-instance-detail.component').then(m => m.ProcessInstanceDetailComponent)
  },
  {
    path: ':id/history',
    loadComponent: () => import('./process-instance-history/component/process-instance-history.component').then(m => m.ProcessInstanceHistoryComponent)
  }
];

