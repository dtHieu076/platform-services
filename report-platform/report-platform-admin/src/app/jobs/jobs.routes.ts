import { Routes } from '@angular/router';

export const jobsRoutes: Routes = [
  {
    path: '',
    data: {
      title: 'Job Monitoring',
      icon: 'heroComputerDesktop',
      breadcrumbs: []
    },
    loadComponent: () =>
      import('./components/jobs.component')
        .then(m => m.JobsComponent)
  }
];
