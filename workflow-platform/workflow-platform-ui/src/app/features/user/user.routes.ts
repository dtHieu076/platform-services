import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    data: {
      title: 'menu.user.list',
      icon: 'users',
    },
    loadComponent: () => import('./user-list/component/user-list.component').then((m) => m.UserListComponent),
  },
  {
    path: 'teams',
    redirectTo: '/teams',
    pathMatch: 'full',
  },
];
