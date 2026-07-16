import { Routes } from '@angular/router';
import { provideState } from '@ngrx/store';
import { provideEffects } from '@ngrx/effects';

import { workerListReducer } from './worker-list/store/worker-list.reducer';
import { WorkerListEffects } from './worker-list/store/worker-list.effect';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./service-list/component/service-list.component').then(
        (m) => m.ServiceListComponent
      )
  },
  {
    path: 'workers',
    loadComponent: () =>
      import('./worker-list/component/worker-list.component').then(
        (m) => m.WorkerListComponent
      )
  },
  {
    path: ':id',
    loadComponent: () =>
      import('./service-detail/component/service-detail.component').then(
        (m) => m.ServiceDetailComponent
      )
  }
];