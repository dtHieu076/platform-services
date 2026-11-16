import { Routes } from '@angular/router';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { OUTBOUND_WEBHOOK_FEATURE_KEY } from './outboundwebhook.constants';
import { OutboundWebhookEffects } from './store/outboundwebhook.effects';
import { outboundWebhookReducer } from './store/outboundwebhook.reducer';

export const OUTBOUND_WEBHOOK_ROUTES: Routes = [
  {
    path: '',
    providers: [
      provideState(OUTBOUND_WEBHOOK_FEATURE_KEY, outboundWebhookReducer),
      provideEffects(OutboundWebhookEffects),
    ],
    children: [
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'overview',
      },
      {
        path: 'overview',
        title: 'menu.outboundWebhook.overview',
        data: {
          title: 'menu.outboundWebhook.overview',
          icon: 'dashboard',
        },
        loadComponent: () =>
          import('./components/overview/outboundwebhookoverview/outboundwebhookoverview.component').then(
            (module) => module.OutboundWebhookOverviewComponent,
          ),
      },
      {
        path: 'endpoints',
        title: 'menu.outboundWebhook.endpointList',
        data: {
          title: 'menu.outboundWebhook.endpointList',
          icon: 'services',
        },
        loadComponent: () =>
          import('./components/endpoint/endpointlist/endpointlist.component').then(
            (module) => module.EndpointListComponent,
          ),
      },
      {
        path: 'endpoints/new',
        title: 'menu.outboundWebhook.endpointCreate',
        data: {
          title: 'menu.outboundWebhook.endpointCreate',
          icon: 'services',
        },
        loadComponent: () =>
          import('./components/endpoint/endpointform/endpointform.component').then(
            (module) => module.EndpointFormComponent,
          ),
      },
      {
        path: 'endpoints/:endpointId/edit',
        title: 'menu.outboundWebhook.endpointEdit',
        data: {
          title: 'menu.outboundWebhook.endpointEdit',
          icon: 'services',
        },
        loadComponent: () =>
          import('./components/endpoint/endpointform/endpointform.component').then(
            (module) => module.EndpointFormComponent,
          ),
      },
      {
        path: 'endpoints/:endpointId',
        title: 'menu.outboundWebhook.endpointDetail',
        data: {
          title: 'menu.outboundWebhook.endpointDetail',
          icon: 'services',
        },
        loadComponent: () =>
          import('./components/endpoint/endpointdetail/endpointdetail.component').then(
            (module) => module.EndpointDetailComponent,
          ),
      },
      {
        path: 'subscriptions',
        title: 'menu.outboundWebhook.subscriptionList',
        data: {
          title: 'menu.outboundWebhook.subscriptionList',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./components/subscription/subscriptionlist/subscriptionlist.component').then(
            (module) => module.SubscriptionListComponent,
          ),
      },
      {
        path: 'subscriptions/new',
        title: 'menu.outboundWebhook.subscriptionCreate',
        data: {
          title: 'menu.outboundWebhook.subscriptionCreate',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./components/subscription/subscriptionform/subscriptionform.component').then(
            (module) => module.SubscriptionFormComponent,
          ),
      },
      {
        path: 'subscriptions/:subscriptionId/edit',
        title: 'menu.outboundWebhook.subscriptionEdit',
        data: {
          title: 'menu.outboundWebhook.subscriptionEdit',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./components/subscription/subscriptionform/subscriptionform.component').then(
            (module) => module.SubscriptionFormComponent,
          ),
      },
      {
        path: 'subscriptions/:subscriptionId',
        title: 'menu.outboundWebhook.subscriptionDetail',
        data: {
          title: 'menu.outboundWebhook.subscriptionDetail',
          icon: 'processDefinitions',
        },
        loadComponent: () =>
          import('./components/subscription/subscriptiondetail/subscriptiondetail.component').then(
            (module) => module.SubscriptionDetailComponent,
          ),
      },
      {
        path: 'deliveries',
        title: 'menu.outboundWebhook.deliveryList',
        data: {
          title: 'menu.outboundWebhook.deliveryList',
          icon: 'reports',
        },
        loadComponent: () =>
          import('./components/delivery/deliverylist/deliverylist.component').then(
            (module) => module.DeliveryListComponent,
          ),
      },
      {
        path: 'failures',
        title: 'menu.outboundWebhook.failureList',
        data: {
          title: 'menu.outboundWebhook.failureList',
          icon: 'incidents',
        },
        loadComponent: () =>
          import('./components/delivery/deadletterlist/deadletterlist.component').then(
            (module) => module.DeadLetterListComponent,
          ),
      },
      {
        path: '**',
        redirectTo: 'overview',
      },
    ],
  },
];
