import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./process-definition-list/component/process-definition-list.component').then(m => m.ProcessDefinitionListComponent)
  },
  {
    path: 'deploy',
    loadComponent: () => import('./process-definition-deploy-form/component/process-definition-deploy-form.component').then(m => m.ProcessDefinitionDeployFormComponent)
  },
  {
    path: ':id',
    loadComponent: () => import('./process-definition-detail/component/process-definition-detail.component').then(m => m.ProcessDefinitionDetailComponent)
  }
];