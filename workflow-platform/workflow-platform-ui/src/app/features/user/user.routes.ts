import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./user-list/component/user-list.component').then(m => m.UserListComponent)
  },
  {
    path: '',
    loadComponent: () => import('./team-list/component/team-list.component').then(m => m.TeamListComponent)
  }
];

