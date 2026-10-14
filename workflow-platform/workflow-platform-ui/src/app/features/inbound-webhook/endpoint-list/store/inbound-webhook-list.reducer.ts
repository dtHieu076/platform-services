import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { EndpointListState, initialEndpointListState } from '../types/inbound-webhook-list.state';
import { InboundWebhookListActions } from './inbound-webhook-list.action';

export const inboundWebhookListReducer = createReducer(
  initialEndpointListState,

  // ----------------------------------------------------------
  // Load list
  // ----------------------------------------------------------
  on(InboundWebhookListActions.loadList, (state, { filter }): EndpointListState => ({
    ...state,
    status: 'loading',
    error: null,
    filter: { ...state.filter, ...filter },
  })),

  on(InboundWebhookListActions.loadListSuccess, (state, { items, pagination }): EndpointListState => ({
    ...state,
    status: 'succeeded',
    items,
    pagination,
    error: null,
  })),

  on(InboundWebhookListActions.loadListFailure, (state, { error }): EndpointListState => ({
    ...state,
    status: 'failed',
    error,
  })),

  on(InboundWebhookListActions.refresh, (state): EndpointListState => ({ ...state, status: 'loading', error: null })),

  // ----------------------------------------------------------
  // Enable
  // ----------------------------------------------------------
  on(InboundWebhookListActions.enableEndpoint, (state, { id }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' },
    rowActionError: clearKey(state.rowActionError, id),
  })),
  on(InboundWebhookListActions.enableEndpointSuccess, (state, { id }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'succeeded' },
    items: state.items.map((e) => (e.id === id ? { ...e, enabled: true, disabledAt: null } : e)),
  })),
  on(InboundWebhookListActions.enableEndpointFailure, (state, { id, error }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  // ----------------------------------------------------------
  // Disable
  // ----------------------------------------------------------
  on(InboundWebhookListActions.disableEndpoint, (state, { id }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' },
    rowActionError: clearKey(state.rowActionError, id),
  })),
  on(InboundWebhookListActions.disableEndpointSuccess, (state, { id }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'succeeded' },
    items: state.items.map((e) => (e.id === id ? { ...e, enabled: false } : e)),
  })),
  on(InboundWebhookListActions.disableEndpointFailure, (state, { id, error }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  // ----------------------------------------------------------
  // Delete
  // ----------------------------------------------------------
  on(InboundWebhookListActions.deleteEndpoint, (state, { id }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' },
    rowActionError: clearKey(state.rowActionError, id),
  })),
  on(InboundWebhookListActions.deleteEndpointSuccess, (state, { id }): EndpointListState => ({
    ...state,
    items: state.items.filter((e) => e.id !== id),
    rowActionStatus: clearKey(state.rowActionStatus, id),
  })),
  on(InboundWebhookListActions.deleteEndpointFailure, (state, { id, error }): EndpointListState => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  on(InboundWebhookListActions.clearRowError, (state, { id }): EndpointListState => ({
    ...state,
    rowActionError: clearKey(state.rowActionError, id),
  })),

  on(InboundWebhookListActions.reset, (): EndpointListState => ({ ...initialEndpointListState })),
);

// ============================================================
// Helpers
// ============================================================

function clearKey<T>(source: Readonly<Record<string, T>>, key: string): Readonly<Record<string, T>> {
  if (!(key in source)) return source;
  const { [key]: _removed, ...rest } = source;
  return rest;
}

export const selectInboundWebhookListState = createFeatureSelector<EndpointListState>('inboundWebhookList');
