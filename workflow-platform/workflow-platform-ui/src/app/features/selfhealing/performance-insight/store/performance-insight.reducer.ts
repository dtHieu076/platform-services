import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { PerformanceInsightActions } from './performance-insight.action';
import { initialPerformanceInsightState, PerformanceInsightState } from '../types/performance-insight.state';
import type { PerformanceInsightListItem, PerformanceInsightStatus } from '../../models';

function statusFromFeedback(feedback: string): PerformanceInsightStatus {
  switch (feedback) {
    case 'USEFUL':
    case 'ACKNOWLEDGED':
      return 'ACKNOWLEDGED';
    case 'FALSE_ALARM':
      return 'FALSE_ALARM';
    case 'DISMISSED':
      return 'DISMISSED';
    default:
      return 'NEW';
  }
}

export const performanceInsightReducer = createReducer(
  initialPerformanceInsightState,

  on(PerformanceInsightActions.loadList, (state, { filter }): PerformanceInsightState => ({
    ...state,
    listStatus: 'loading',
    listError: null,
    filter: filter ? { ...state.filter, ...filter } : state.filter,
  })),
  on(PerformanceInsightActions.loadListSuccess, (state, { items, pagination }): PerformanceInsightState => ({
    ...state,
    listStatus: 'succeeded',
    items,
    pagination,
    listError: null,
  })),
  on(PerformanceInsightActions.loadListFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    listStatus: 'failed',
    listError: error,
  })),
  on(PerformanceInsightActions.changeFilter, (state, { patch }): PerformanceInsightState => ({
    ...state,
    filter: { ...state.filter, ...patch, page: patch.page ?? 1 },
  })),
  on(PerformanceInsightActions.refresh, (state): PerformanceInsightState => ({
    ...state,
    listStatus: 'loading',
    listError: null,
  })),

  on(PerformanceInsightActions.loadDetail, (state): PerformanceInsightState => ({
    ...state,
    detailStatus: 'loading',
    detailError: null,
  })),
  on(PerformanceInsightActions.loadDetailSuccess, (state, { detail }): PerformanceInsightState => ({
    ...state,
    detailStatus: 'succeeded',
    detail,
    detailError: null,
  })),
  on(PerformanceInsightActions.loadDetailFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    detailStatus: 'failed',
    detailError: error,
  })),

  on(PerformanceInsightActions.submitFeedback, (state): PerformanceInsightState => ({
    ...state,
    feedbackStatus: 'loading',
    feedbackError: null,
  })),
  on(PerformanceInsightActions.submitFeedbackSuccess, (state, { id, feedback }): PerformanceInsightState => {
    const newStatus = statusFromFeedback(feedback);
    const updatedItems = state.items.map((item) => (item.id === id ? { ...item, status: newStatus } : item));
    const updatedDetail: PerformanceInsightState['detail'] =
      state.detail && state.detail.id === id ? { ...state.detail, status: newStatus } : state.detail;

    return {
      ...state,
      feedbackStatus: 'succeeded',
      feedbackError: null,
      items: updatedItems,
      detail: updatedDetail,
      lastFeedbackSubmitted: { insightId: id, feedback, at: Date.now() },
    };
  }),
  on(PerformanceInsightActions.submitFeedbackFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    feedbackStatus: 'failed',
    feedbackError: error,
  })),
  on(PerformanceInsightActions.clearFeedbackError, (state): PerformanceInsightState => ({
    ...state,
    feedbackError: null,
  })),

  on(PerformanceInsightActions.reset, (): PerformanceInsightState => ({
    ...initialPerformanceInsightState,
  })),

  on(PerformanceInsightActions.setTab, (state, { tab }): PerformanceInsightState => ({
    ...state,
    activeTab: tab,
  })),

  on(PerformanceInsightActions.loadHealth, (state): PerformanceInsightState => ({
    ...state,
    healthStatus: 'loading',
    healthError: null,
  })),
  on(PerformanceInsightActions.loadHealthSuccess, (state, { health }): PerformanceInsightState => ({
    ...state,
    healthStatus: 'succeeded',
    health,
  })),
  on(PerformanceInsightActions.loadHealthFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    healthStatus: 'failed',
    healthError: error,
  })),

  on(PerformanceInsightActions.loadWatchlist, (state): PerformanceInsightState => ({
    ...state,
    watchlistStatus: 'loading',
    watchlistError: null,
  })),
  on(PerformanceInsightActions.loadWatchlistSuccess, (state, { elements }): PerformanceInsightState => ({
    ...state,
    watchlistStatus: 'succeeded',
    watchlist: elements,
  })),
  on(PerformanceInsightActions.loadWatchlistFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    watchlistStatus: 'failed',
    watchlistError: error,
  })),

  on(PerformanceInsightActions.loadAlertConfig, (state): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'loading',
    alertConfigError: null,
  })),
  on(PerformanceInsightActions.loadAlertConfigSuccess, (state, { config }): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'succeeded',
    alertConfig: config,
  })),
  on(PerformanceInsightActions.loadAlertConfigFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'failed',
    alertConfigError: error,
  })),

  on(PerformanceInsightActions.saveAlertConfig, (state): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'loading',
    alertConfigError: null,
  })),
  on(PerformanceInsightActions.saveAlertConfigSuccess, (state, { config }): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'succeeded',
    alertConfig: config,
  })),
  on(PerformanceInsightActions.saveAlertConfigFailure, (state, { error }): PerformanceInsightState => ({
    ...state,
    alertConfigStatus: 'failed',
    alertConfigError: error,
  })),
);

export const selectPerformanceInsightState = createFeatureSelector<PerformanceInsightState>('performanceInsight');
