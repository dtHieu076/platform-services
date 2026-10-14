import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { WebhookEndpointResponse } from '../../models';
import { EndpointListFilter } from '../types/inbound-webhook-list.state';

export const InboundWebhookListActions = createActionGroup({
  source: 'InboundWebhookList',
  events: {
    // ----------------------------------------------------------
    // Load list
    // ----------------------------------------------------------
    'Load List': props<{ filter: Partial<EndpointListFilter> }>(),
    'Load List Success': props<{
      items: WebhookEndpointResponse[];
      pagination: Pagination | null;
    }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    Refresh: emptyProps(),

    // ----------------------------------------------------------
    // Row actions: enable / disable / delete
    // ----------------------------------------------------------
    'Enable Endpoint': props<{ id: string }>(),
    'Enable Endpoint Success': props<{ id: string }>(),
    'Enable Endpoint Failure': props<{ id: string; error: ApplicationError }>(),

    'Disable Endpoint': props<{ id: string }>(),
    'Disable Endpoint Success': props<{ id: string }>(),
    'Disable Endpoint Failure': props<{ id: string; error: ApplicationError }>(),

    'Delete Endpoint': props<{ id: string }>(),
    'Delete Endpoint Success': props<{ id: string }>(),
    'Delete Endpoint Failure': props<{ id: string; error: ApplicationError }>(),

    'Clear Row Error': props<{ id: string }>(),

    Reset: emptyProps(),
  },
});
