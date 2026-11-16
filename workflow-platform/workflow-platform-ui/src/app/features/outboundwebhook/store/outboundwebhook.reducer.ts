import { createReducer, on } from '@ngrx/store';
import { OutboundWebhookActions } from './outboundwebhook.actions';
import { initialOutboundWebhookState } from './outboundwebhook.state';

const upsert = <T extends { id: string }>(items: T[], value: T): T[] =>
  items.some((item) => item.id === value.id)
    ? items.map((item) => (item.id === value.id ? value : item))
    : [value, ...items];

export const outboundWebhookReducer = createReducer(
  initialOutboundWebhookState,
  on(OutboundWebhookActions.loadEndpoints, (state) => ({ ...state, loadingEndpoints: true, error: null })),
  on(OutboundWebhookActions.loadEndpointsSuccess, (state, { response, query }) => ({
    ...state,
    endpoints: response.items,
    endpointTotal: response.totalItems,
    endpointQuery: query,
    loadingEndpoints: false,
  })),
  on(OutboundWebhookActions.loadEndpointsFailure, (state, { error }) => ({ ...state, loadingEndpoints: false, error })),
  on(OutboundWebhookActions.loadEndpoint, (state) => ({ ...state, loadingEndpoint: true, error: null })),
  on(OutboundWebhookActions.loadEndpointSuccess, (state, { endpoint }) => ({
    ...state,
    selectedEndpoint: endpoint,
    endpoints: upsert(state.endpoints, endpoint),
    loadingEndpoint: false,
  })),
  on(OutboundWebhookActions.loadEndpointFailure, (state, { error }) => ({ ...state, loadingEndpoint: false, error })),
  on(OutboundWebhookActions.createEndpoint, OutboundWebhookActions.updateEndpoint, (state) => ({
    ...state,
    savingEndpoint: true,
    error: null,
  })),
  on(OutboundWebhookActions.createEndpointSuccess, (state, { response }) => ({
    ...state,
    selectedEndpoint: response.endpoint,
    endpoints: upsert(state.endpoints, response.endpoint),
    endpointTotal: state.endpointTotal + (state.endpoints.some((item) => item.id === response.endpoint.id) ? 0 : 1),
    revealedSecret: response.fullSecret,
    savingEndpoint: false,
  })),
  on(OutboundWebhookActions.updateEndpointSuccess, (state, { endpoint }) => ({
    ...state,
    selectedEndpoint: endpoint,
    endpoints: upsert(state.endpoints, endpoint),
    savingEndpoint: false,
  })),
  on(
    OutboundWebhookActions.createEndpointFailure,
    OutboundWebhookActions.updateEndpointFailure,
    OutboundWebhookActions.pauseEndpointFailure,
    OutboundWebhookActions.activateEndpointFailure,
    OutboundWebhookActions.deleteEndpointFailure,
    (state, { error }) => ({ ...state, savingEndpoint: false, error }),
  ),
  on(
    OutboundWebhookActions.pauseEndpoint,
    OutboundWebhookActions.activateEndpoint,
    OutboundWebhookActions.deleteEndpoint,
    (state) => ({ ...state, savingEndpoint: true, error: null }),
  ),
  on(OutboundWebhookActions.pauseEndpointSuccess, (state, { endpointId }) => ({
    ...state,
    endpoints: state.endpoints.map((item) => (item.id === endpointId ? { ...item, status: 'PAUSED' } : item)),
    selectedEndpoint:
      state.selectedEndpoint?.id === endpointId
        ? { ...state.selectedEndpoint, status: 'PAUSED' }
        : state.selectedEndpoint,
    savingEndpoint: false,
  })),
  on(OutboundWebhookActions.activateEndpointSuccess, (state, { endpointId }) => ({
    ...state,
    endpoints: state.endpoints.map((item) => (item.id === endpointId ? { ...item, status: 'ACTIVE' } : item)),
    selectedEndpoint:
      state.selectedEndpoint?.id === endpointId
        ? { ...state.selectedEndpoint, status: 'ACTIVE' }
        : state.selectedEndpoint,
    savingEndpoint: false,
  })),
  on(OutboundWebhookActions.deleteEndpointSuccess, (state, { endpointId }) => ({
    ...state,
    endpoints: state.endpoints.filter((item) => item.id !== endpointId),
    endpointTotal: Math.max(0, state.endpointTotal - 1),
    selectedEndpoint: state.selectedEndpoint?.id === endpointId ? null : state.selectedEndpoint,
    savingEndpoint: false,
  })),
  on(OutboundWebhookActions.testEndpoint, (state) => ({
    ...state,
    testingEndpoint: true,
    endpointTestResult: null,
    error: null,
  })),
  on(OutboundWebhookActions.testEndpointSuccess, (state, { result }) => ({
    ...state,
    endpointTestResult: result,
    testingEndpoint: false,
  })),
  on(OutboundWebhookActions.testEndpointFailure, (state, { error }) => ({ ...state, testingEndpoint: false, error })),
  on(OutboundWebhookActions.rotateEndpointSecret, (state) => ({ ...state, rotatingSecret: true, error: null })),
  on(OutboundWebhookActions.rotateEndpointSecretSuccess, (state, { response }) => ({
    ...state,
    selectedEndpoint: response.endpoint,
    endpoints: upsert(state.endpoints, response.endpoint),
    revealedSecret: response.fullSecret,
    rotatingSecret: false,
  })),
  on(OutboundWebhookActions.rotateEndpointSecretFailure, (state, { error }) => ({
    ...state,
    rotatingSecret: false,
    error,
  })),
  on(OutboundWebhookActions.loadSubscriptions, (state) => ({ ...state, loadingSubscriptions: true, error: null })),
  on(OutboundWebhookActions.loadSubscriptionsSuccess, (state, { response, query }) => ({
    ...state,
    subscriptions: response.items,
    subscriptionTotal: response.totalItems,
    subscriptionQuery: query,
    loadingSubscriptions: false,
  })),
  on(OutboundWebhookActions.loadSubscriptionsFailure, (state, { error }) => ({
    ...state,
    loadingSubscriptions: false,
    error,
  })),
  on(OutboundWebhookActions.loadSubscription, (state) => ({ ...state, loadingSubscription: true, error: null })),
  on(OutboundWebhookActions.loadSubscriptionSuccess, (state, { subscription }) => ({
    ...state,
    selectedSubscription: subscription,
    subscriptions: upsert(state.subscriptions, subscription),
    loadingSubscription: false,
  })),
  on(OutboundWebhookActions.loadSubscriptionFailure, (state, { error }) => ({
    ...state,
    loadingSubscription: false,
    error,
  })),
  on(
    OutboundWebhookActions.createSubscription,
    OutboundWebhookActions.updateSubscription,
    OutboundWebhookActions.pauseSubscription,
    OutboundWebhookActions.activateSubscription,
    OutboundWebhookActions.deleteSubscription,
    (state) => ({ ...state, savingSubscription: true, error: null }),
  ),
  on(OutboundWebhookActions.createSubscriptionSuccess, (state, { subscription }) => ({
    ...state,
    selectedSubscription: subscription,
    subscriptions: upsert(state.subscriptions, subscription),
    subscriptionTotal:
      state.subscriptionTotal + (state.subscriptions.some((item) => item.id === subscription.id) ? 0 : 1),
    savingSubscription: false,
  })),
  on(OutboundWebhookActions.updateSubscriptionSuccess, (state, { subscription }) => ({
    ...state,
    selectedSubscription: subscription,
    subscriptions: upsert(state.subscriptions, subscription),
    savingSubscription: false,
  })),
  on(
    OutboundWebhookActions.createSubscriptionFailure,
    OutboundWebhookActions.updateSubscriptionFailure,
    OutboundWebhookActions.pauseSubscriptionFailure,
    OutboundWebhookActions.activateSubscriptionFailure,
    OutboundWebhookActions.deleteSubscriptionFailure,
    (state, { error }) => ({ ...state, savingSubscription: false, error }),
  ),
  on(OutboundWebhookActions.pauseSubscriptionSuccess, (state, { subscriptionId }) => ({
    ...state,
    subscriptions: state.subscriptions.map((item) =>
      item.id === subscriptionId ? { ...item, status: 'PAUSED' } : item,
    ),
    selectedSubscription:
      state.selectedSubscription?.id === subscriptionId
        ? { ...state.selectedSubscription, status: 'PAUSED' }
        : state.selectedSubscription,
    savingSubscription: false,
  })),
  on(OutboundWebhookActions.activateSubscriptionSuccess, (state, { subscriptionId }) => ({
    ...state,
    subscriptions: state.subscriptions.map((item) =>
      item.id === subscriptionId ? { ...item, status: 'ACTIVE' } : item,
    ),
    selectedSubscription:
      state.selectedSubscription?.id === subscriptionId
        ? { ...state.selectedSubscription, status: 'ACTIVE' }
        : state.selectedSubscription,
    savingSubscription: false,
  })),
  on(OutboundWebhookActions.deleteSubscriptionSuccess, (state, { subscriptionId }) => ({
    ...state,
    subscriptions: state.subscriptions.filter((item) => item.id !== subscriptionId),
    subscriptionTotal: Math.max(0, state.subscriptionTotal - 1),
    selectedSubscription: state.selectedSubscription?.id === subscriptionId ? null : state.selectedSubscription,
    savingSubscription: false,
  })),
  on(OutboundWebhookActions.testSubscriptionMatch, (state) => ({
    ...state,
    testingSubscription: true,
    subscriptionTestResult: null,
    error: null,
  })),
  on(OutboundWebhookActions.testSubscriptionMatchSuccess, (state, { result }) => ({
    ...state,
    subscriptionTestResult: result,
    testingSubscription: false,
  })),
  on(OutboundWebhookActions.testSubscriptionMatchFailure, (state, { error }) => ({
    ...state,
    testingSubscription: false,
    error,
  })),
  on(OutboundWebhookActions.loadAttempts, (state) => ({ ...state, loadingAttempts: true, error: null })),
  on(OutboundWebhookActions.loadAttemptsSuccess, (state, { response }) => ({
    ...state,
    attempts: response.items,
    attemptTotal: response.totalItems,
    loadingAttempts: false,
  })),
  on(OutboundWebhookActions.loadAttemptsFailure, (state, { error }) => ({ ...state, loadingAttempts: false, error })),
  on(OutboundWebhookActions.loadDeadLetters, (state) => ({ ...state, loadingDeadLetters: true, error: null })),
  on(OutboundWebhookActions.loadDeadLettersSuccess, (state, { response }) => ({
    ...state,
    deadLetters: response.items,
    deadLetterTotal: response.totalItems,
    loadingDeadLetters: false,
  })),
  on(OutboundWebhookActions.loadDeadLettersFailure, (state, { error }) => ({
    ...state,
    loadingDeadLetters: false,
    error,
  })),
  on(OutboundWebhookActions.replayEvent, (state, { eventId }) => ({
    ...state,
    replayingEventIds: state.replayingEventIds.includes(eventId)
      ? state.replayingEventIds
      : [...state.replayingEventIds, eventId],
    error: null,
  })),
  on(OutboundWebhookActions.replayEventSuccess, (state, { eventId }) => ({
    ...state,
    replayingEventIds: state.replayingEventIds.filter((id) => id !== eventId),
    deadLetters: state.deadLetters.filter((item) => item.id !== eventId),
    deadLetterTotal: Math.max(0, state.deadLetterTotal - 1),
  })),
  on(OutboundWebhookActions.replayEventFailure, (state, { eventId, error }) => ({
    ...state,
    replayingEventIds: state.replayingEventIds.filter((id) => id !== eventId),
    error,
  })),
  on(OutboundWebhookActions.loadMetrics, (state) => ({ ...state, loadingMetrics: true, error: null })),
  on(OutboundWebhookActions.loadMetricsSuccess, (state, { metrics }) => ({ ...state, metrics, loadingMetrics: false })),
  on(OutboundWebhookActions.loadMetricsFailure, (state, { error }) => ({ ...state, loadingMetrics: false, error })),
  on(OutboundWebhookActions.loadOverview, (state) => ({ ...state, loadingOverview: true, error: null })),
  on(OutboundWebhookActions.loadOverviewSuccess, (state, { overview }) => ({
    ...state,
    overview,
    loadingOverview: false,
  })),
  on(OutboundWebhookActions.loadOverviewFailure, (state, { error }) => ({ ...state, loadingOverview: false, error })),
  on(OutboundWebhookActions.loadEventTypes, (state) => ({ ...state, loadingEventTypes: true, error: null })),
  on(OutboundWebhookActions.loadEventTypesSuccess, (state, { eventTypes }) => ({
    ...state,
    eventTypes,
    loadingEventTypes: false,
  })),
  on(OutboundWebhookActions.loadEventTypesFailure, (state, { error }) => ({
    ...state,
    loadingEventTypes: false,
    error,
  })),
  on(OutboundWebhookActions.clearSelectedEndpoint, (state) => ({ ...state, selectedEndpoint: null, metrics: null })),
  on(OutboundWebhookActions.clearSelectedSubscription, (state) => ({ ...state, selectedSubscription: null })),
  on(OutboundWebhookActions.clearEndpointTestResult, (state) => ({ ...state, endpointTestResult: null })),
  on(OutboundWebhookActions.clearSubscriptionTestResult, (state) => ({ ...state, subscriptionTestResult: null })),
  on(OutboundWebhookActions.clearRevealedSecret, (state) => ({ ...state, revealedSecret: null })),
  on(OutboundWebhookActions.clearError, (state) => ({ ...state, error: null })),
  on(OutboundWebhookActions.reset, () => initialOutboundWebhookState),
);
