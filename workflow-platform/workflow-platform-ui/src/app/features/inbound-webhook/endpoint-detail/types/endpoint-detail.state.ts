import { ApplicationError } from '../../../../core/http/http-error.util';
import { OperationStatus } from '../../../../share/state/operation-status';
import { Pagination } from '../../../../share/contracts/http/pagination';
import {
  WebhookEndpointResponse,
  WebhookEventDetailResponse,
  WebhookEventResponse,
  WebhookStatsResponse,
  WebhookTestResultResponse,
} from '../../models';

/** 3 tab của màn hình chi tiết endpoint. */
export type EndpointDetailTab = 'config' | 'events' | 'test';

/** Slice load metadata endpoint. */
export interface EndpointDetailLoadState {
  readonly status: OperationStatus;
  readonly endpoint: WebhookEndpointResponse | null;
  readonly error: ApplicationError | null;
}

/** Filter event log. */
export interface EndpointDetailEventsFilter {
  page: number;
  pageSize: number;
  status?: string;
}

/** Slice event log. */
export interface EndpointDetailEventsState {
  readonly status: OperationStatus;
  readonly items: readonly WebhookEventResponse[];
  readonly pagination: Pagination | null;
  readonly error: ApplicationError | null;
  readonly filter: EndpointDetailEventsFilter;
}

/** Slice thống kê 24h. */
export interface EndpointDetailStatsState {
  readonly status: OperationStatus;
  readonly data: WebhookStatsResponse | null;
  readonly error: ApplicationError | null;
}

/** Slice test tab. */
export interface EndpointDetailTestState {
  readonly status: OperationStatus;
  readonly result: WebhookTestResultResponse | null;
  readonly error: ApplicationError | null;
}

/** Slice event detail modal. */
export interface EndpointDetailEventDetailState {
  readonly status: OperationStatus;
  readonly data: WebhookEventDetailResponse | null;
  readonly error: ApplicationError | null;
}

/** Slice action generic (enable/disable/delete/rotate). */
export interface EndpointDetailActionState {
  readonly status: OperationStatus;
  readonly error: ApplicationError | null;
}

/** Secret được trả về sau khi rotate key (show-once). */
export interface RotatedSecretState {
  readonly publicUrl: string;
  readonly checksumKey: string;
  readonly warning: string;
}

export interface EndpointDetailState {
  readonly activeTab: EndpointDetailTab;
  readonly endpointId: string | null;

  readonly load: EndpointDetailLoadState;
  readonly events: EndpointDetailEventsState;
  readonly stats: EndpointDetailStatsState;
  readonly test: EndpointDetailTestState;

  readonly eventDetail: EndpointDetailEventDetailState;
  readonly showEventDetailModal: boolean;
  readonly selectedEventId: string | null;

  readonly showRotateKeyModal: boolean;
  readonly rotateKey: EndpointDetailActionState;
  readonly rotatedSecret: RotatedSecretState | null;

  readonly toggleEnabled: EndpointDetailActionState;
  readonly delete: EndpointDetailActionState;
}

export const initialEndpointDetailEventsFilter: EndpointDetailEventsFilter = {
  page: 1,
  pageSize: 20,
};

export const initialEndpointDetailState: EndpointDetailState = {
  activeTab: 'config',
  endpointId: null,

  load: { status: 'idle', endpoint: null, error: null },
  events: {
    status: 'idle',
    items: [],
    pagination: null,
    error: null,
    filter: initialEndpointDetailEventsFilter,
  },
  stats: { status: 'idle', data: null, error: null },
  test: { status: 'idle', result: null, error: null },

  eventDetail: { status: 'idle', data: null, error: null },
  showEventDetailModal: false,
  selectedEventId: null,

  showRotateKeyModal: false,
  rotateKey: { status: 'idle', error: null },
  rotatedSecret: null,

  toggleEnabled: { status: 'idle', error: null },
  delete: { status: 'idle', error: null },
};
