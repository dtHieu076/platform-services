import { createReducer, on } from '@ngrx/store';
import { IncidentDetailState, initialIncidentDetailState } from '../types/incident-detail.state';
import { IncidentDetailActions } from './incident-detail.action';

export const incidentDetailReducer = createReducer(
  initialIncidentDetailState,
  on(IncidentDetailActions.loadDetail, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(IncidentDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    detail: response,
  })),
  on(IncidentDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(IncidentDetailActions.retry, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(IncidentDetailActions.retrySuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(IncidentDetailActions.retryFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(IncidentDetailActions.resolve, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(IncidentDetailActions.resolveSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: response,
  })),
  on(IncidentDetailActions.resolveFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(IncidentDetailActions.bulkRetry, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(IncidentDetailActions.bulkRetrySuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(IncidentDetailActions.bulkRetryFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(IncidentDetailActions.reset, () => ({
    ...initialIncidentDetailState,
  })),
);
