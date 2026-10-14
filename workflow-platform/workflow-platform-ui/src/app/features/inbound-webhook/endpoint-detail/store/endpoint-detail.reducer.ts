import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { EndpointDetailState, initialEndpointDetailState } from '../types/endpoint-detail.state';
import { EndpointDetailActions } from './endpoint-detail.action';

export const endpointDetailReducer = createReducer(
  initialEndpointDetailState,

  // ============================================================
  // Load detail
  // ============================================================
  on(EndpointDetailActions.loadDetail, (state, { id }): EndpointDetailState => ({
    ...state,
    endpointId: id,
    load: { ...state.load, status: 'loading', error: null },
  })),

  on(EndpointDetailActions.loadDetailSuccess, (state, { endpoint }): EndpointDetailState => ({
    ...state,
    load: { status: 'succeeded', endpoint, error: null },
  })),

  on(EndpointDetailActions.loadDetailFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    load: { ...state.load, status: 'failed', error },
  })),

  on(EndpointDetailActions.refreshDetail, (state): EndpointDetailState => ({
    ...state,
    load: { ...state.load, status: 'loading', error: null },
  })),

  // ============================================================
  // Tab
  // ============================================================
  on(EndpointDetailActions.setActiveTab, (state, { tab }): EndpointDetailState => ({
    ...state,
    activeTab: tab,
  })),

  // ============================================================
  // Events
  // ============================================================
  on(EndpointDetailActions.loadEvents, (state): EndpointDetailState => ({
    ...state,
    events: { ...state.events, status: 'loading', error: null },
  })),

  on(EndpointDetailActions.loadEventsSuccess, (state, { items, pagination }): EndpointDetailState => ({
    ...state,
    events: { ...state.events, status: 'succeeded', items, pagination, error: null },
  })),

  on(EndpointDetailActions.loadEventsFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    events: { ...state.events, status: 'failed', error },
  })),

  on(EndpointDetailActions.changeEventsPage, (state, { page }): EndpointDetailState => ({
    ...state,
    events: { ...state.events, filter: { ...state.events.filter, page } },
  })),

  on(EndpointDetailActions.changeEventsPageSize, (state, { pageSize }): EndpointDetailState => ({
    ...state,
    events: {
      ...state.events,
      filter: { ...state.events.filter, pageSize, page: 1 },
    },
  })),

  on(EndpointDetailActions.changeEventsStatus, (state, { status }): EndpointDetailState => ({
    ...state,
    events: {
      ...state.events,
      filter: { ...state.events.filter, status, page: 1 },
    },
  })),

  // ============================================================
  // Event detail modal
  // ============================================================
  on(EndpointDetailActions.openEventDetail, (state, { eventId }): EndpointDetailState => ({
    ...state,
    showEventDetailModal: true,
    selectedEventId: eventId,
    eventDetail: { status: 'loading', data: null, error: null },
  })),

  on(EndpointDetailActions.closeEventDetail, (state): EndpointDetailState => ({
    ...state,
    showEventDetailModal: false,
    selectedEventId: null,
  })),

  on(EndpointDetailActions.loadEventDetailSuccess, (state, { event }): EndpointDetailState => ({
    ...state,
    eventDetail: { status: 'succeeded', data: event, error: null },
  })),

  on(EndpointDetailActions.loadEventDetailFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    eventDetail: { ...state.eventDetail, status: 'failed', error },
  })),

  // ============================================================
  // Stats
  // ============================================================
  on(EndpointDetailActions.loadStats, (state): EndpointDetailState => ({
    ...state,
    stats: { ...state.stats, status: 'loading', error: null },
  })),

  on(EndpointDetailActions.loadStatsSuccess, (state, { stats }): EndpointDetailState => ({
    ...state,
    stats: { status: 'succeeded', data: stats, error: null },
  })),

  on(EndpointDetailActions.loadStatsFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    stats: { ...state.stats, status: 'failed', error },
  })),

  // ============================================================
  // Test
  // ============================================================
  on(EndpointDetailActions.testEndpoint, (state): EndpointDetailState => ({
    ...state,
    test: { status: 'loading', result: null, error: null },
  })),

  on(EndpointDetailActions.testEndpointSuccess, (state, { result }): EndpointDetailState => ({
    ...state,
    test: { status: 'succeeded', result, error: null },
  })),

  on(EndpointDetailActions.testEndpointFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    test: { status: 'failed', result: null, error },
  })),

  on(EndpointDetailActions.resetTestResult, (state): EndpointDetailState => ({
    ...state,
    test: { status: 'idle', result: null, error: null },
  })),

  // ============================================================
  // Rotate key
  // ============================================================
  on(EndpointDetailActions.openRotateKeyModal, (state): EndpointDetailState => ({
    ...state,
    showRotateKeyModal: true,
    rotateKey: { status: 'idle', error: null },
  })),

  on(EndpointDetailActions.closeRotateKeyModal, (state): EndpointDetailState => ({
    ...state,
    showRotateKeyModal: false,
  })),

  on(EndpointDetailActions.rotateKey, (state): EndpointDetailState => ({
    ...state,
    rotateKey: { status: 'loading', error: null },
  })),

  on(EndpointDetailActions.rotateKeySuccess, (state, { publicUrl, checksumKey, warning }): EndpointDetailState => ({
    ...state,
    showRotateKeyModal: false,
    rotateKey: { status: 'succeeded', error: null },
    rotatedSecret: { publicUrl, checksumKey, warning },
  })),

  on(EndpointDetailActions.rotateKeyFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    rotateKey: { status: 'failed', error },
  })),

  on(EndpointDetailActions.dismissRotatedSecret, (state): EndpointDetailState => ({
    ...state,
    rotatedSecret: null,
  })),

  // ============================================================
  // Toggle enable/disable
  // ============================================================
  on(EndpointDetailActions.enableEndpoint, EndpointDetailActions.disableEndpoint, (state): EndpointDetailState => ({
    ...state,
    toggleEnabled: { status: 'loading', error: null },
  })),

  on(EndpointDetailActions.enableEndpointSuccess, (state): EndpointDetailState => ({
    ...state,
    toggleEnabled: { status: 'succeeded', error: null },
    load: state.load.endpoint ? { ...state.load, endpoint: { ...state.load.endpoint, enabled: true } } : state.load,
  })),

  on(EndpointDetailActions.disableEndpointSuccess, (state): EndpointDetailState => ({
    ...state,
    toggleEnabled: { status: 'succeeded', error: null },
    load: state.load.endpoint ? { ...state.load, endpoint: { ...state.load.endpoint, enabled: false } } : state.load,
  })),

  on(
    EndpointDetailActions.enableEndpointFailure,
    EndpointDetailActions.disableEndpointFailure,
    (state, { error }): EndpointDetailState => ({
      ...state,
      toggleEnabled: { status: 'failed', error },
    }),
  ),

  // ============================================================
  // Delete
  // ============================================================
  on(EndpointDetailActions.deleteEndpoint, (state): EndpointDetailState => ({
    ...state,
    delete: { status: 'loading', error: null },
  })),

  on(EndpointDetailActions.deleteEndpointSuccess, (state): EndpointDetailState => ({
    ...state,
    delete: { status: 'succeeded', error: null },
  })),

  on(EndpointDetailActions.deleteEndpointFailure, (state, { error }): EndpointDetailState => ({
    ...state,
    delete: { status: 'failed', error },
  })),

  // ============================================================
  // Clear / reset
  // ============================================================
  on(EndpointDetailActions.clearActionError, (state): EndpointDetailState => ({
    ...state,
    toggleEnabled: { ...state.toggleEnabled, error: null },
    delete: { ...state.delete, error: null },
    rotateKey: { ...state.rotateKey, error: null },
  })),

  on(EndpointDetailActions.reset, (): EndpointDetailState => ({ ...initialEndpointDetailState })),
);

export const selectEndpointDetailState = createFeatureSelector<EndpointDetailState>('endpointDetail');
