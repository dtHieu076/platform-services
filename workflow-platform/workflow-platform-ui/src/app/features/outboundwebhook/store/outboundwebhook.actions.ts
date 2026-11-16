import { createActionGroup, emptyProps, props } from '@ngrx/store';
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
  OutboundWebhookError,
  OutboundWebhookEventType,
  OutboundWebhookMetrics,
  OutboundWebhookOverview,
  OutboundWebhookPageResponse,
  OutboundWebhookSubscription,
  OutboundWebhookSubscriptionQuery,
  ReplayOutboundWebhookEventRequest,
  RotateOutboundWebhookSecretRequest,
  TestOutboundWebhookEndpointRequest,
  TestOutboundWebhookSubscriptionRequest,
  TestOutboundWebhookSubscriptionResponse,
  UpdateOutboundWebhookEndpointRequest,
  UpdateOutboundWebhookSubscriptionRequest,
} from '../models/outboundwebhook.model';
export const OutboundWebhookActions = createActionGroup({
  source: 'Outbound Webhook',
  events: {
    // ========================================================================
    // Endpoints
    // ========================================================================
    'Load Endpoints': props<{
      query: OutboundWebhookEndpointQuery;
    }>(),
    'Load Endpoints Success': props<{
      response: OutboundWebhookPageResponse<OutboundWebhookEndpoint>;
      query: OutboundWebhookEndpointQuery;
    }>(),
    'Load Endpoints Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Load Endpoint': props<{
      endpointId: string;
    }>(),
    'Load Endpoint Success': props<{
      endpoint: OutboundWebhookEndpoint;
    }>(),
    'Load Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Create Endpoint': props<{
      request: CreateOutboundWebhookEndpointRequest;
    }>(),
    'Create Endpoint Success': props<{
      response: OutboundWebhookEndpointCreatedResponse;
    }>(),
    'Create Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Update Endpoint': props<{
      endpointId: string;
      request: UpdateOutboundWebhookEndpointRequest;
    }>(),
    'Update Endpoint Success': props<{
      endpoint: OutboundWebhookEndpoint;
    }>(),
    'Update Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Pause Endpoint': props<{
      endpointId: string;
    }>(),
    'Pause Endpoint Success': props<{
      endpointId: string;
    }>(),
    'Pause Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Activate Endpoint': props<{
      endpointId: string;
    }>(),
    'Activate Endpoint Success': props<{
      endpointId: string;
    }>(),
    'Activate Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Delete Endpoint': props<{
      endpointId: string;
    }>(),
    'Delete Endpoint Success': props<{
      endpointId: string;
    }>(),
    'Delete Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Test Endpoint': props<{
      endpointId: string;
      request: TestOutboundWebhookEndpointRequest;
    }>(),
    'Test Endpoint Success': props<{
      result: OutboundWebhookEndpointTestResponse;
    }>(),
    'Test Endpoint Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Rotate Endpoint Secret': props<{
      endpointId: string;
      request: RotateOutboundWebhookSecretRequest;
    }>(),
    'Rotate Endpoint Secret Success': props<{
      response: OutboundWebhookEndpointCreatedResponse;
    }>(),
    'Rotate Endpoint Secret Failure': props<{
      error: OutboundWebhookError;
    }>(),
    // ========================================================================
    // Subscriptions
    // ========================================================================
    'Load Subscriptions': props<{
      query: OutboundWebhookSubscriptionQuery;
    }>(),
    'Load Subscriptions Success': props<{
      response: OutboundWebhookPageResponse<OutboundWebhookSubscription>;
      query: OutboundWebhookSubscriptionQuery;
    }>(),
    'Load Subscriptions Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Load Subscription': props<{
      subscriptionId: string;
    }>(),
    'Load Subscription Success': props<{
      subscription: OutboundWebhookSubscription;
    }>(),
    'Load Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Create Subscription': props<{
      request: CreateOutboundWebhookSubscriptionRequest;
    }>(),
    'Create Subscription Success': props<{
      subscription: OutboundWebhookSubscription;
    }>(),
    'Create Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Update Subscription': props<{
      subscriptionId: string;
      request: UpdateOutboundWebhookSubscriptionRequest;
    }>(),
    'Update Subscription Success': props<{
      subscription: OutboundWebhookSubscription;
    }>(),
    'Update Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Pause Subscription': props<{
      subscriptionId: string;
    }>(),
    'Pause Subscription Success': props<{
      subscriptionId: string;
    }>(),
    'Pause Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Activate Subscription': props<{
      subscriptionId: string;
    }>(),
    'Activate Subscription Success': props<{
      subscriptionId: string;
    }>(),
    'Activate Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Delete Subscription': props<{
      subscriptionId: string;
    }>(),
    'Delete Subscription Success': props<{
      subscriptionId: string;
    }>(),
    'Delete Subscription Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Test Subscription Match': props<{
      subscriptionId: string;
      request: TestOutboundWebhookSubscriptionRequest;
    }>(),
    'Test Subscription Match Success': props<{
      result: TestOutboundWebhookSubscriptionResponse;
    }>(),
    'Test Subscription Match Failure': props<{
      error: OutboundWebhookError;
    }>(),
    // ========================================================================
    // Deliveries and dead letters
    // ========================================================================
    'Load Attempts': props<{
      endpointId: string;
      query: OutboundWebhookAttemptQuery;
    }>(),
    'Load Attempts Success': props<{
      response: OutboundWebhookPageResponse<OutboundWebhookDeliveryAttempt>;
    }>(),
    'Load Attempts Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Load Dead Letters': props<{
      endpointId: string;
      query: OutboundWebhookDeadLetterQuery;
    }>(),
    'Load Dead Letters Success': props<{
      response: OutboundWebhookPageResponse<OutboundWebhookDeadLetter>;
    }>(),
    'Load Dead Letters Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Replay Event': props<{
      eventId: string;
      request: ReplayOutboundWebhookEventRequest;
    }>(),
    'Replay Event Success': props<{
      eventId: string;
    }>(),
    'Replay Event Failure': props<{
      eventId: string;
      error: OutboundWebhookError;
    }>(),
    // ========================================================================
    // Metrics, overview and event catalog
    // ========================================================================
    'Load Metrics': props<{
      endpointId: string;
    }>(),
    'Load Metrics Success': props<{
      metrics: OutboundWebhookMetrics;
    }>(),
    'Load Metrics Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Load Overview': emptyProps(),
    'Load Overview Success': props<{
      overview: OutboundWebhookOverview;
    }>(),
    'Load Overview Failure': props<{
      error: OutboundWebhookError;
    }>(),
    'Load Event Types': emptyProps(),
    'Load Event Types Success': props<{
      eventTypes: OutboundWebhookEventType[];
    }>(),
    'Load Event Types Failure': props<{
      error: OutboundWebhookError;
    }>(),
    // ========================================================================
    // Local-state actions
    // ========================================================================
    'Clear Selected Endpoint': emptyProps(),
    'Clear Selected Subscription': emptyProps(),
    'Clear Endpoint Test Result': emptyProps(),
    'Clear Subscription Test Result': emptyProps(),
    'Clear Revealed Secret': emptyProps(),
    'Clear Error': emptyProps(),
    Reset: emptyProps(),
  },
});
