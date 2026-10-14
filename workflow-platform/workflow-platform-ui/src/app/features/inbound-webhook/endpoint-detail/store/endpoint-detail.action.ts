import { createActionGroup, emptyProps, props } from '@ngrx/store';

import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http/pagination';
import {
  WebhookEndpointResponse,
  WebhookEventDetailResponse,
  WebhookEventResponse,
  WebhookStatsResponse,
  WebhookTestResultResponse,
} from '../../models';
import { EndpointDetailTab } from '../types/endpoint-detail.state';

export const EndpointDetailActions = createActionGroup({
  source: 'EndpointDetail',
  events: {
    // ============================================================
    // Load detail
    // ============================================================
    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ endpoint: WebhookEndpointResponse }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),
    'Refresh Detail': emptyProps(),

    // ============================================================
    // Tab
    // ============================================================
    'Set Active Tab': props<{ tab: EndpointDetailTab }>(),

    // ============================================================
    // Event log
    // ============================================================
    'Load Events': props<{ id: string }>(),
    'Load Events Success': props<{
      items: WebhookEventResponse[];
      pagination: Pagination | null;
    }>(),
    'Load Events Failure': props<{ error: ApplicationError }>(),
    'Change Events Page': props<{ page: number }>(),
    'Change Events Page Size': props<{ pageSize: number }>(),
    'Change Events Status': props<{ status: string | undefined }>(),

    // ============================================================
    // Event detail modal
    // ============================================================
    'Open Event Detail': props<{ endpointId: string; eventId: string }>(),
    'Close Event Detail': emptyProps(),
    'Load Event Detail Success': props<{ event: WebhookEventDetailResponse }>(),
    'Load Event Detail Failure': props<{ error: ApplicationError }>(),

    // ============================================================
    // Stats
    // ============================================================
    'Load Stats': props<{ id: string }>(),
    'Load Stats Success': props<{ stats: WebhookStatsResponse }>(),
    'Load Stats Failure': props<{ error: ApplicationError }>(),

    // ============================================================
    // Test
    // ============================================================
    'Test Endpoint': props<{ id: string }>(),
    'Test Endpoint Success': props<{ result: WebhookTestResultResponse }>(),
    'Test Endpoint Failure': props<{ error: ApplicationError }>(),
    'Reset Test Result': emptyProps(),

    // ============================================================
    // Rotate key
    // ============================================================
    'Open Rotate Key Modal': emptyProps(),
    'Close Rotate Key Modal': emptyProps(),
    'Rotate Key': props<{ id: string; reason?: string }>(),
    'Rotate Key Success': props<{
      publicUrl: string;
      checksumKey: string;
      warning: string;
    }>(),
    'Rotate Key Failure': props<{ error: ApplicationError }>(),
    'Dismiss Rotated Secret': emptyProps(),

    // ============================================================
    // Enable / Disable
    // ============================================================
    'Enable Endpoint': props<{ id: string }>(),
    'Enable Endpoint Success': emptyProps(),
    'Enable Endpoint Failure': props<{ error: ApplicationError }>(),

    'Disable Endpoint': props<{ id: string }>(),
    'Disable Endpoint Success': emptyProps(),
    'Disable Endpoint Failure': props<{ error: ApplicationError }>(),

    // ============================================================
    // Delete
    // ============================================================
    'Delete Endpoint': props<{ id: string }>(),
    'Delete Endpoint Success': emptyProps(),
    'Delete Endpoint Failure': props<{ error: ApplicationError }>(),

    // ============================================================
    // Clear errors
    // ============================================================
    'Clear Action Error': emptyProps(),

    Reset: emptyProps(),
  },
});
