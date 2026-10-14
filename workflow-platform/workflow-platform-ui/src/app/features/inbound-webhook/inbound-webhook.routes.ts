import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';

import { EndpointDetailEffects } from './endpoint-detail/store/endpoint-detail.effect';
import { endpointDetailReducer } from './endpoint-detail/store/endpoint-detail.reducer';
import { EndpointListEffects } from './endpoint-list/store/inbound-webhook-list.effect';
import { inboundWebhookListReducer } from './endpoint-list/store/inbound-webhook-list.reducer';
import { EndpointWizardEffects } from './endpoint-wizard/store/endpoint-wizard.effect';
import { endpointWizardReducer } from './endpoint-wizard/store/endpoint-wizard.reducer';

export const routes: Routes = [
  {
    path: '',
    providers: [
      provideState('inboundWebhookList', inboundWebhookListReducer),
      provideState('endpointWizard', endpointWizardReducer),
      provideState('endpointDetail', endpointDetailReducer),
      provideEffects(EndpointListEffects, EndpointWizardEffects, EndpointDetailEffects),
    ],
    children: [
      {
        path: '',
        pathMatch: 'full',
        data: {
          title: 'menu.inboundWebhook.list',
          icon: 'webhook',
        },
        loadComponent: () =>
          import('./endpoint-list/component/endpoint-list.component').then((m) => m.EndpointListComponent),
      },
      {
        path: 'new',
        data: {
          title: 'menu.inboundWebhook.create',
          icon: 'webhook',
        },
        loadComponent: () =>
          import('./endpoint-wizard/component/endpoint-wizard.component').then((m) => m.EndpointWizardComponent),
      },
      {
        path: ':id',
        data: {
          title: 'menu.inboundWebhook.detail',
          icon: 'webhook',
        },
        loadComponent: () =>
          import('./endpoint-detail/component/endpoint-detail.component').then((m) => m.EndpointDetailComponent),
      },
    ],
  },
];
