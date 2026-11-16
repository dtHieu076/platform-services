import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { FailureInboxActions } from './failure-inbox.action';
import { FailureInboxState, initialFailureInboxState } from '../types/failure-inbox.state';

export const failureInboxReducer = createReducer(
  initialFailureInboxState,

  on(FailureInboxActions.loadList, (state, { filter }): FailureInboxState => ({
    ...state,
    status: 'loading',
    error: null,
    filter: filter ? { ...state.filter, ...filter } : state.filter,
  })),

  on(FailureInboxActions.loadListSuccess, (state, { items, pagination }): FailureInboxState => ({
    ...state,
    status: 'succeeded',
    items,
    pagination,
    error: null,
  })),

  on(FailureInboxActions.loadListFailure, (state, { error }): FailureInboxState => ({
    ...state,
    status: 'failed',
    error,
  })),

  // ─── Summary ─────────────────────────────────────
  on(FailureInboxActions.loadSummary, (state): FailureInboxState => ({
    ...state,
    summaryStatus: 'loading',
    summaryError: null,
  })),
  on(FailureInboxActions.loadRoiSummary, (state): FailureInboxState => ({
    ...state,
    roiSummaryStatus: 'loading',
    roiSummaryError: null,
  })),
  on(FailureInboxActions.loadRoiSummarySuccess, (state, { roi }): FailureInboxState => ({
    ...state,
    roiSummaryStatus: 'succeeded',
    roiSummary: roi,
    roiSummaryError: null,
  })),
  on(FailureInboxActions.loadRoiSummaryFailure, (state, { error }): FailureInboxState => ({
    ...state,
    roiSummaryStatus: 'failed',
    roiSummaryError: error,
  })),
  on(FailureInboxActions.loadSummarySuccess, (state, { summary }): FailureInboxState => ({
    ...state,
    summaryStatus: 'succeeded',
    summary,
    summaryError: null,
  })),

  on(FailureInboxActions.loadSummaryFailure, (state, { error }): FailureInboxState => ({
    ...state,
    summaryStatus: 'failed',
    summaryError: error,
  })),

  on(FailureInboxActions.changeFilter, (state, { patch }): FailureInboxState => ({
    ...state,
    filter: { ...state.filter, ...patch, page: patch.page ?? 1 },
  })),

  on(FailureInboxActions.refresh, (state): FailureInboxState => ({
    ...state,
    status: 'loading',
    error: null,
  })),

  on(FailureInboxActions.reset, (): FailureInboxState => ({ ...initialFailureInboxState })),
);

export const selectFailureInboxState = createFeatureSelector<FailureInboxState>('failureInbox');
