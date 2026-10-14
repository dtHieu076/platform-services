import { inject, Injectable } from '@angular/core';

import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';

import {
  CreateWebhookEndpointRequest,
  RotateWebhookSecretRequest,
  UpdateWebhookEndpointRequest,
  WebhookEndpointCreatedResponse,
  WebhookEndpointResponse,
  WebhookEventDetailResponse,
  WebhookEventResponse,
  WebhookPagedData,
  WebhookStatsResponse,
  WebhookTestResultResponse,
} from '../models';

export interface ListEndpointsQuery {
  readonly page?: number;
  readonly pageSize?: number;
  readonly search?: string;
  readonly provider?: string;
  readonly enabled?: boolean;
  readonly sortBy?: string;
  readonly sortDir?: 'asc' | 'desc';
}

export interface ListEventsQuery {
  readonly page?: number;
  readonly pageSize?: number;
  readonly status?: string;
  readonly receivedAfter?: string;
  readonly receivedBefore?: string;
}

@Injectable({ providedIn: 'root' })
export class InboundWebhookService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/inbound-webhooks/endpoints';

  private opts(params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment: this.env.current(), params };
  }

  // ============================================================
  // ENDPOINT CRUD
  // ============================================================

  list(query: ListEndpointsQuery = {}) {
    return this.http.getJson<ApiResponse<WebhookPagedData<WebhookEndpointResponse>>>(
      this.root,
      this.opts({
        page: query.page ?? 1,
        pageSize: query.pageSize ?? 20,
        search: query.search,
        provider: query.provider,
        enabled: query.enabled,
        sortBy: query.sortBy ?? 'createdAt',
        sortDir: query.sortDir ?? 'desc',
      }),
    );
  }

  getById(id: string) {
    return this.http.getJson<ApiResponse<WebhookEndpointResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.opts(),
    );
  }

  create(body: CreateWebhookEndpointRequest) {
    return this.http.postJson<ApiResponse<WebhookEndpointCreatedResponse>, CreateWebhookEndpointRequest>(
      this.root,
      body,
      this.opts(),
    );
  }

  update(id: string, body: UpdateWebhookEndpointRequest) {
    return this.http.putJson<ApiResponse<WebhookEndpointResponse>, UpdateWebhookEndpointRequest>(
      `${this.root}/${encodeURIComponent(id)}`,
      body,
      this.opts(),
    );
  }

  rotateSecret(id: string, body: RotateWebhookSecretRequest = {}) {
    return this.http.postJson<ApiResponse<WebhookEndpointCreatedResponse>, RotateWebhookSecretRequest>(
      `${this.root}/${encodeURIComponent(id)}/rotate-secret`,
      body,
      this.opts(),
    );
  }

  enable(id: string) {
    return this.http.postJson<void>(`${this.root}/${encodeURIComponent(id)}/enable`, {}, this.opts());
  }

  disable(id: string) {
    return this.http.postJson<void>(`${this.root}/${encodeURIComponent(id)}/disable`, {}, this.opts());
  }

  delete(id: string) {
    return this.http.deleteJson<void>(`${this.root}/${encodeURIComponent(id)}`, this.opts());
  }

  test(id: string) {
    return this.http.postJson<ApiResponse<WebhookTestResultResponse>>(
      `${this.root}/${encodeURIComponent(id)}/test`,
      {},
      this.opts(),
    );
  }

  // ============================================================
  // EVENTS
  // ============================================================

  listEvents(id: string, query: ListEventsQuery = {}) {
    return this.http.getJson<ApiResponse<WebhookPagedData<WebhookEventResponse>>>(
      `${this.root}/${encodeURIComponent(id)}/events`,
      this.opts({
        page: query.page ?? 1,
        pageSize: query.pageSize ?? 20,
        status: query.status,
        receivedAfter: query.receivedAfter,
        receivedBefore: query.receivedBefore,
      }),
    );
  }

  getEventDetail(endpointId: string, eventId: string) {
    return this.http.getJson<ApiResponse<WebhookEventDetailResponse>>(
      `${this.root}/${encodeURIComponent(endpointId)}/events/${encodeURIComponent(eventId)}`,
      this.opts(),
    );
  }

  // ============================================================
  // STATS
  // ============================================================

  getStats(id: string) {
    return this.http.getJson<ApiResponse<WebhookStatsResponse>>(
      `${this.root}/${encodeURIComponent(id)}/stats`,
      this.opts(),
    );
  }
}
