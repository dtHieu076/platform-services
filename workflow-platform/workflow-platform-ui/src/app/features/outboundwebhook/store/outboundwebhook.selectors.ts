import { createFeatureSelector, createSelector } from '@ngrx/store';
import { OUTBOUND_WEBHOOK_FEATURE_KEY } from '../outboundwebhook.constants';
import { OutboundWebhookState } from './outboundwebhook.state';

export const selectOutboundWebhookState = createFeatureSelector<OutboundWebhookState>(OUTBOUND_WEBHOOK_FEATURE_KEY);
export const selectEndpoints = createSelector(selectOutboundWebhookState, (state) => state.endpoints);
export const selectEndpointTotal = createSelector(selectOutboundWebhookState, (state) => state.endpointTotal);
export const selectEndpointQuery = createSelector(selectOutboundWebhookState, (state) => state.endpointQuery);
export const selectSelectedEndpoint = createSelector(selectOutboundWebhookState, (state) => state.selectedEndpoint);
export const selectSubscriptions = createSelector(selectOutboundWebhookState, (state) => state.subscriptions);
export const selectSubscriptionTotal = createSelector(selectOutboundWebhookState, (state) => state.subscriptionTotal);
export const selectSubscriptionQuery = createSelector(selectOutboundWebhookState, (state) => state.subscriptionQuery);
export const selectSelectedSubscription = createSelector(
  selectOutboundWebhookState,
  (state) => state.selectedSubscription,
);
export const selectAttempts = createSelector(selectOutboundWebhookState, (state) => state.attempts);
export const selectAttemptTotal = createSelector(selectOutboundWebhookState, (state) => state.attemptTotal);
export const selectDeadLetters = createSelector(selectOutboundWebhookState, (state) => state.deadLetters);
export const selectDeadLetterTotal = createSelector(selectOutboundWebhookState, (state) => state.deadLetterTotal);
export const selectMetrics = createSelector(selectOutboundWebhookState, (state) => state.metrics);
export const selectOverview = createSelector(selectOutboundWebhookState, (state) => state.overview);
export const selectEventTypes = createSelector(selectOutboundWebhookState, (state) => state.eventTypes);
export const selectEndpointTestResult = createSelector(selectOutboundWebhookState, (state) => state.endpointTestResult);
export const selectSubscriptionTestResult = createSelector(
  selectOutboundWebhookState,
  (state) => state.subscriptionTestResult,
);
export const selectRevealedSecret = createSelector(selectOutboundWebhookState, (state) => state.revealedSecret);
export const selectReplayingEventIds = createSelector(selectOutboundWebhookState, (state) => state.replayingEventIds);
export const selectOutboundWebhookError = createSelector(selectOutboundWebhookState, (state) => state.error);
export const selectLoadingEndpoints = createSelector(selectOutboundWebhookState, (state) => state.loadingEndpoints);
export const selectLoadingEndpoint = createSelector(selectOutboundWebhookState, (state) => state.loadingEndpoint);
export const selectSavingEndpoint = createSelector(selectOutboundWebhookState, (state) => state.savingEndpoint);
export const selectTestingEndpoint = createSelector(selectOutboundWebhookState, (state) => state.testingEndpoint);
export const selectRotatingSecret = createSelector(selectOutboundWebhookState, (state) => state.rotatingSecret);
export const selectLoadingSubscriptions = createSelector(
  selectOutboundWebhookState,
  (state) => state.loadingSubscriptions,
);
export const selectLoadingSubscription = createSelector(
  selectOutboundWebhookState,
  (state) => state.loadingSubscription,
);
export const selectSavingSubscription = createSelector(selectOutboundWebhookState, (state) => state.savingSubscription);
export const selectTestingSubscription = createSelector(
  selectOutboundWebhookState,
  (state) => state.testingSubscription,
);
export const selectLoadingAttempts = createSelector(selectOutboundWebhookState, (state) => state.loadingAttempts);
export const selectLoadingDeadLetters = createSelector(selectOutboundWebhookState, (state) => state.loadingDeadLetters);
export const selectLoadingMetrics = createSelector(selectOutboundWebhookState, (state) => state.loadingMetrics);
export const selectLoadingOverview = createSelector(selectOutboundWebhookState, (state) => state.loadingOverview);
export const selectLoadingEventTypes = createSelector(selectOutboundWebhookState, (state) => state.loadingEventTypes);
export const selectEndpointDetailViewModel = createSelector(
  selectSelectedEndpoint,
  selectMetrics,
  selectSubscriptions,
  selectLoadingEndpoint,
  selectLoadingMetrics,
  selectOutboundWebhookError,
  (endpoint, metrics, subscriptions, loadingEndpoint, loadingMetrics, error) => ({
    endpoint,
    metrics,
    subscriptions: endpoint ? subscriptions.filter((item) => item.endpointId === endpoint.id) : [],
    loading: loadingEndpoint || loadingMetrics,
    error,
  }),
);
export const selectSubscriptionDetailViewModel = createSelector(
  selectSelectedSubscription,
  selectEndpoints,
  selectEventTypes,
  selectLoadingSubscription,
  selectOutboundWebhookError,
  (subscription, endpoints, eventTypes, loading, error) => ({
    subscription,
    endpoint: subscription ? (endpoints.find((item) => item.id === subscription.endpointId) ?? null) : null,
    eventTypes,
    loading,
    error,
  }),
);
export const selectEndpointListViewModel = createSelector(
  selectEndpoints,
  selectEndpointTotal,
  selectEndpointQuery,
  selectLoadingEndpoints,
  selectSavingEndpoint,
  selectOutboundWebhookError,
  (endpoints, total, query, loading, saving, error) => ({ endpoints, total, query, loading, saving, error }),
);
export const selectSubscriptionListViewModel = createSelector(
  selectSubscriptions,
  selectSubscriptionTotal,
  selectSubscriptionQuery,
  selectEndpoints,
  selectLoadingSubscriptions,
  selectSavingSubscription,
  selectOutboundWebhookError,
  (subscriptions, total, query, endpoints, loading, saving, error) => ({
    subscriptions,
    total,
    query,
    endpoints,
    loading,
    saving,
    error,
  }),
);
