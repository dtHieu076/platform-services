import {
  OutboundWebhookDeadLetter,
  OutboundWebhookDeliveryAttempt,
  OutboundWebhookEndpoint,
  OutboundWebhookEndpointQuery,
  OutboundWebhookEndpointTestResponse,
  OutboundWebhookError,
  OutboundWebhookEventType,
  OutboundWebhookMetrics,
  OutboundWebhookOverview,
  OutboundWebhookSubscription,
  OutboundWebhookSubscriptionQuery,
  TestOutboundWebhookSubscriptionResponse,
} from '../models/outboundwebhook.model';
import { DEFAULT_ENDPOINT_QUERY, DEFAULT_SUBSCRIPTION_QUERY } from '../outboundwebhook.constants';

export interface OutboundWebhookState {
  endpoints: OutboundWebhookEndpoint[];
  endpointTotal: number;
  endpointQuery: OutboundWebhookEndpointQuery;
  selectedEndpoint: OutboundWebhookEndpoint | null;
  subscriptions: OutboundWebhookSubscription[];
  subscriptionTotal: number;
  subscriptionQuery: OutboundWebhookSubscriptionQuery;
  selectedSubscription: OutboundWebhookSubscription | null;
  attempts: OutboundWebhookDeliveryAttempt[];
  attemptTotal: number;
  deadLetters: OutboundWebhookDeadLetter[];
  deadLetterTotal: number;
  metrics: OutboundWebhookMetrics | null;
  overview: OutboundWebhookOverview | null;
  eventTypes: OutboundWebhookEventType[];
  endpointTestResult: OutboundWebhookEndpointTestResponse | null;
  subscriptionTestResult: TestOutboundWebhookSubscriptionResponse | null;
  revealedSecret: string | null;
  replayingEventIds: string[];
  loadingEndpoints: boolean;
  loadingEndpoint: boolean;
  savingEndpoint: boolean;
  testingEndpoint: boolean;
  rotatingSecret: boolean;
  loadingSubscriptions: boolean;
  loadingSubscription: boolean;
  savingSubscription: boolean;
  testingSubscription: boolean;
  loadingAttempts: boolean;
  loadingDeadLetters: boolean;
  loadingMetrics: boolean;
  loadingOverview: boolean;
  loadingEventTypes: boolean;
  error: OutboundWebhookError | null;
}

export const initialOutboundWebhookState: OutboundWebhookState = {
  endpoints: [],
  endpointTotal: 0,
  endpointQuery: DEFAULT_ENDPOINT_QUERY,
  selectedEndpoint: null,
  subscriptions: [],
  subscriptionTotal: 0,
  subscriptionQuery: DEFAULT_SUBSCRIPTION_QUERY,
  selectedSubscription: null,
  attempts: [],
  attemptTotal: 0,
  deadLetters: [],
  deadLetterTotal: 0,
  metrics: null,
  overview: null,
  eventTypes: [],
  endpointTestResult: null,
  subscriptionTestResult: null,
  revealedSecret: null,
  replayingEventIds: [],
  loadingEndpoints: false,
  loadingEndpoint: false,
  savingEndpoint: false,
  testingEndpoint: false,
  rotatingSecret: false,
  loadingSubscriptions: false,
  loadingSubscription: false,
  savingSubscription: false,
  testingSubscription: false,
  loadingAttempts: false,
  loadingDeadLetters: false,
  loadingMetrics: false,
  loadingOverview: false,
  loadingEventTypes: false,
  error: null,
};
