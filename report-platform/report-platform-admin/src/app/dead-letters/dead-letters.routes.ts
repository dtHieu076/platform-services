import { Routes } from '@angular/router';

export const deadLettersRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Dead Letter Queue',
      icon: 'heroExclamationTriangle',
      breadcrumbs: []
    },
    loadComponent: () =>
      import('./components/dead-letters.component')
        .then(m => m.DeadLettersComponent)
  }
];
