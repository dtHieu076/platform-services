import { Routes } from '@angular/router';

export const sharePermissionsRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Share Scope Settings',
      icon: 'heroKey',
      breadcrumbs: []
    },
    loadComponent: () =>
      import('./components/share-permissions.component')
        .then(m => m.SharePermissionsComponent)
  }
];
