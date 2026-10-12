import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';

import { BackgroundJobProgressEffects } from '../background-job/background-job-progress-modal/store/background-job-progress.effect';
import { backgroundJobProgressReducer } from '../background-job/background-job-progress-modal/store/background-job-progress.reducer';

import { ProcessDefinitionDeployFormEffects } from './process-definition-deploy-form/store/process-definition-deploy-form.effect';
import { processDefinitionDeployFormReducer } from './process-definition-deploy-form/store/process-definition-deploy-form.reducer';
import { ProcessDefinitionDetailEffects } from './process-definition-detail/store/process-definition-detail.effect';
import { processDefinitionDetailReducer } from './process-definition-detail/store/process-definition-detail.reducer';
import { ProcessDefinitionListEffects } from './process-definition-list/store/process-definition-list.effect';
import { processDefinitionListReducer } from './process-definition-list/store/process-definition-list.reducer';

export const routes: Routes = [
  {
    path: '',
    providers: [
      provideState('processDefinitionList', processDefinitionListReducer),
      provideState('processDefinitionDetail', processDefinitionDetailReducer),
      provideState('processDefinitionDeployForm', processDefinitionDeployFormReducer),
      provideState('backgroundJobProgress', backgroundJobProgressReducer),
      provideEffects(
        ProcessDefinitionListEffects,
        ProcessDefinitionDetailEffects,
        ProcessDefinitionDeployFormEffects,
        BackgroundJobProgressEffects,
      ),
    ],
    children: [
      {
        path: '',
        pathMatch: 'full',
        data: {
          title: 'menu.processDefinition.list',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./process-definition-list/component/process-definition-list.component').then(
            (m) => m.ProcessDefinitionListComponent,
          ),
      },
      {
        path: 'deploy',
        data: {
          title: 'menu.processDefinition.deploy',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./process-definition-deploy-form/component/process-definition-deploy-form.component').then(
            (m) => m.ProcessDefinitionDeployFormComponent,
          ),
      },
      {
        path: ':id',
        data: {
          title: 'menu.processDefinition.detail',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./process-definition-detail/component/process-definition-detail.component').then(
            (m) => m.ProcessDefinitionDetailComponent,
          ),
      },
    ],
  },
];
