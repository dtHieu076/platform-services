import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { ApiResponse } from '../../../share/contracts/http';
import {
  CreateOutboundWebhookEndpointRequest,
  CreateOutboundWebhookSubscriptionRequest,
  OutboundWebhookAttemptQuery,
  OutboundWebhookDeadLetter,
  OutboundWebhookDeadLetterQuery,
  OutboundWebhookDeliveryAttempt,
  OutboundWebhookEndpoint,
  OutboundWebhookEndpointCreatedResponse,
  OutboundWebhookEndpointQuery,
  OutboundWebhookEndpointTestResponse,
  OutboundWebhookEventType,
  OutboundWebhookMetrics,
  OutboundWebhookOverview,
  OutboundWebhookPageResponse,
  OutboundWebhookSubscription,
  OutboundWebhookSubscriptionQuery,
  ReplayOutboundWebhookEventRequest,
  ReplayOutboundWebhookEventResponse,
  RotateOutboundWebhookSecretRequest,
  TestOutboundWebhookEndpointRequest,
  TestOutboundWebhookSubscriptionRequest,
  TestOutboundWebhookSubscriptionResponse,
  UpdateOutboundWebhookEndpointRequest,
  UpdateOutboundWebhookSubscriptionRequest,
} from '../models/outboundwebhook.model';

function unwrapData<T>(res: ApiResponse<T>): T {
  if (res?.data === undefined || res?.data === null) {
    throw new Error('Empty response data');
  }
  return res.data;
}

@Injectable({
  providedIn: 'root',
})
export class OutboundWebhookService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/outbound-webhooks';
  private opts(params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment: this.env.current(), params };
  }
  // ===========================================================================
  // Endpoints
  // ===========================================================================
  listEndpoints(query: OutboundWebhookEndpointQuery): Observable<OutboundWebhookPageResponse<OutboundWebhookEndpoint>> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookPageResponse<OutboundWebhookEndpoint>>>(
        `${this.root}/endpoints`,
        this.opts({
          page: query.page,
          size: query.size,
          search: query.search || undefined,
          status: query.status || undefined,
        }),
      )
      .pipe(map(unwrapData));
  }
  getEndpoint(endpointId: string): Observable<OutboundWebhookEndpoint> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookEndpoint>>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}`,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  createEndpoint(request: CreateOutboundWebhookEndpointRequest): Observable<OutboundWebhookEndpointCreatedResponse> {
    return this.http
      .postJson<ApiResponse<OutboundWebhookEndpointCreatedResponse>, CreateOutboundWebhookEndpointRequest>(
        `${this.root}/endpoints`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  updateEndpoint(
    endpointId: string,
    request: UpdateOutboundWebhookEndpointRequest,
  ): Observable<OutboundWebhookEndpoint> {
    return this.http
      .putJson<ApiResponse<OutboundWebhookEndpoint>, UpdateOutboundWebhookEndpointRequest>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  pauseEndpoint(endpointId: string): Observable<void> {
    return this.http.postJson<void>(`${this.root}/endpoints/${encodeURIComponent(endpointId)}/pause`, {}, this.opts());
  }
  activateEndpoint(endpointId: string): Observable<void> {
    return this.http.postJson<void>(
      `${this.root}/endpoints/${encodeURIComponent(endpointId)}/activate`,
      {},
      this.opts(),
    );
  }
  deleteEndpoint(endpointId: string): Observable<void> {
    return this.http.deleteJson<void>(`${this.root}/endpoints/${encodeURIComponent(endpointId)}`, this.opts());
  }
  testEndpoint(
    endpointId: string,
    request: TestOutboundWebhookEndpointRequest,
  ): Observable<OutboundWebhookEndpointTestResponse> {
    return this.http
      .postJson<ApiResponse<OutboundWebhookEndpointTestResponse>, TestOutboundWebhookEndpointRequest>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}/test`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  rotateEndpointSecret(
    endpointId: string,
    request: RotateOutboundWebhookSecretRequest,
  ): Observable<OutboundWebhookEndpointCreatedResponse> {
    return this.http
      .postJson<ApiResponse<OutboundWebhookEndpointCreatedResponse>, RotateOutboundWebhookSecretRequest>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}/rotate-secret`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  // ===========================================================================
  // Subscriptions
  // ===========================================================================
  listSubscriptions(
    query: OutboundWebhookSubscriptionQuery,
  ): Observable<OutboundWebhookPageResponse<OutboundWebhookSubscription>> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookPageResponse<OutboundWebhookSubscription>>>(
        `${this.root}/subscriptions`,
        this.opts({
          page: query.page,
          size: query.size,
          endpointId: query.endpointId || undefined,
          status: query.status || undefined,
        }),
      )
      .pipe(map(unwrapData));
  }
  getSubscription(subscriptionId: string): Observable<OutboundWebhookSubscription> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookSubscription>>(
        `${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}`,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  createSubscription(request: CreateOutboundWebhookSubscriptionRequest): Observable<OutboundWebhookSubscription> {
    return this.http
      .postJson<ApiResponse<OutboundWebhookSubscription>, CreateOutboundWebhookSubscriptionRequest>(
        `${this.root}/subscriptions`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  updateSubscription(
    subscriptionId: string,
    request: UpdateOutboundWebhookSubscriptionRequest,
  ): Observable<OutboundWebhookSubscription> {
    return this.http
      .putJson<ApiResponse<OutboundWebhookSubscription>, UpdateOutboundWebhookSubscriptionRequest>(
        `${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  pauseSubscription(subscriptionId: string): Observable<void> {
    return this.http.postJson<void>(
      `${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}/pause`,
      {},
      this.opts(),
    );
  }
  activateSubscription(subscriptionId: string): Observable<void> {
    return this.http.postJson<void>(
      `${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}/activate`,
      {},
      this.opts(),
    );
  }
  deleteSubscription(subscriptionId: string): Observable<void> {
    return this.http.deleteJson<void>(`${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}`, this.opts());
  }
  testSubscriptionMatch(
    subscriptionId: string,
    request: TestOutboundWebhookSubscriptionRequest,
  ): Observable<TestOutboundWebhookSubscriptionResponse> {
    return this.http
      .postJson<ApiResponse<TestOutboundWebhookSubscriptionResponse>, TestOutboundWebhookSubscriptionRequest>(
        `${this.root}/subscriptions/${encodeURIComponent(subscriptionId)}/test-match`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  // ===========================================================================
  // Delivery attempts and dead letters
  // ===========================================================================
  listAttempts(
    endpointId: string,
    query: OutboundWebhookAttemptQuery,
  ): Observable<OutboundWebhookPageResponse<OutboundWebhookDeliveryAttempt>> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookPageResponse<OutboundWebhookDeliveryAttempt>>>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}/attempts`,
        this.opts({
          page: query.page,
          size: query.size,
          from: query.from || undefined,
          to: query.to || undefined,
        }),
      )
      .pipe(map(unwrapData));
  }
  listDeadLetters(
    endpointId: string,
    query: OutboundWebhookDeadLetterQuery,
  ): Observable<OutboundWebhookPageResponse<OutboundWebhookDeadLetter>> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookPageResponse<OutboundWebhookDeadLetter>>>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}/dead-letters`,
        this.opts({
          page: query.page,
          size: query.size,
        }),
      )
      .pipe(map(unwrapData));
  }
  replayEvent(
    eventId: string,
    request: ReplayOutboundWebhookEventRequest,
  ): Observable<ReplayOutboundWebhookEventResponse> {
    return this.http
      .postJson<ApiResponse<ReplayOutboundWebhookEventResponse>, ReplayOutboundWebhookEventRequest>(
        `${this.root}/events/${encodeURIComponent(eventId)}/replay`,
        request,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  // ===========================================================================
  // Metrics, overview and event catalog
  // ===========================================================================
  getEndpointMetrics(endpointId: string): Observable<OutboundWebhookMetrics> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookMetrics>>(
        `${this.root}/endpoints/${encodeURIComponent(endpointId)}/metrics`,
        this.opts(),
      )
      .pipe(map(unwrapData));
  }
  getOverview(): Observable<OutboundWebhookOverview> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookOverview>>(`${this.root}/overview`, this.opts())
      .pipe(map(unwrapData));
  }
  listEventTypes(): Observable<OutboundWebhookEventType[]> {
    return this.http
      .getJson<ApiResponse<OutboundWebhookEventType[]>>(`${this.root}/event-types`, this.opts())
      .pipe(map((res) => res?.data ?? []));
  }
}
