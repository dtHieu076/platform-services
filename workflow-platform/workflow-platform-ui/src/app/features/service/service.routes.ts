import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';

import { ServiceDetailEffects } from './service-detail/store/service-detail.effect';
import { serviceDetailReducer } from './service-detail/store/service-detail.reducer';
import { ServiceListEffects } from './service-list/store/service-list.effect';
import { serviceListReducer } from './service-list/store/service-list.reducer';
import { WorkerListEffects } from './worker-list/store/worker-list.effect';
import { workerListReducer } from './worker-list/store/worker-list.reducer';

export const routes: Routes = [
  {
    path: '',
    providers: [
      provideState('serviceList', serviceListReducer),
      provideState('serviceDetail', serviceDetailReducer),
      provideState('workerList', workerListReducer),
      provideEffects(ServiceListEffects, ServiceDetailEffects, WorkerListEffects),
    ],
    children: [
      {
        path: '',
        pathMatch: 'full',
        data: {
          title: 'menu.service.list',
          icon: 'services',
        },
        loadComponent: () =>
          import('./service-list/component/service-list.component').then((m) => m.ServiceListComponent),
      },
      {
        path: 'workers',
        data: {
          title: 'menu.service.workers',
          icon: 'workers',
        },
        loadComponent: () => import('./worker-list/component/worker-list.component').then((m) => m.WorkerListComponent),
      },
      {
        path: ':id',
        data: {
          title: 'menu.service.detail',
          icon: 'services',
        },
        loadComponent: () =>
          import('./service-detail/component/service-detail.component').then((m) => m.ServiceDetailComponent),
      },
    ],
  },
];
