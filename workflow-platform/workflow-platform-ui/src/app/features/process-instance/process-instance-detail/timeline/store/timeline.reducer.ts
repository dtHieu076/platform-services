import { createFeatureSelector, createReducer, on } from '@ngrx/store';
import { initialTimelineState, TimelineState } from '../types/timeline.state';
import { TimelineActions } from './timeline.action';

export const timelineReducer = createReducer(
  initialTimelineState,

  on(TimelineActions.loadTimeline, (state, { instanceId, pageSize }): TimelineState => ({
    ...state,
    status: 'loading',
    error: null,
    instanceId,
    pageSize: pageSize ?? state.pageSize,
    events: [],
    page: 1,
    totalItems: 0,
    loadingMore: false,
    expandedEventIds: new Set(),
  })),

  on(TimelineActions.loadTimelineSuccess, (state, { response }): TimelineState => ({
    ...state,
    status: 'succeeded',
    error: null,
    events: response.items ?? [],
    totalItems: response.totalItems ?? 0,
    page: response.page ?? 1,
    pageSize: response.pageSize ?? state.pageSize,
  })),

  on(TimelineActions.loadTimelineFailure, (state, { error }): TimelineState => ({
    ...state,
    status: 'failed',
    error,
  })),

  on(TimelineActions.loadMore, (state): TimelineState => ({
    ...state,
    loadingMore: true,
  })),

  on(TimelineActions.loadMoreSuccess, (state, { response }): TimelineState => ({
    ...state,
    events: [...state.events, ...(response.items ?? [])],
    totalItems: response.totalItems ?? state.totalItems,
    page: response.page ?? state.page,
    loadingMore: false,
  })),

  on(TimelineActions.loadMoreFailure, (state, { error }): TimelineState => ({
    ...state,
    loadingMore: false,
    error,
  })),

  on(TimelineActions.toggleEventExpand, (state, { eventId }): TimelineState => {
    const next = new Set(state.expandedEventIds);
    if (next.has(eventId)) next.delete(eventId);
    else next.add(eventId);
    return { ...state, expandedEventIds: next };
  }),

  on(TimelineActions.setFilterCategory, (state, { category }): TimelineState => ({
    ...state,
    filterCategory: category,
  })),

  on(TimelineActions.setOnlyErrors, (state, { value }): TimelineState => ({
    ...state,
    onlyErrors: value,
  })),

  on(TimelineActions.setSearchQuery, (state, { query }): TimelineState => ({
    ...state,
    searchQuery: query,
  })),

  on(TimelineActions.reset, (): TimelineState => initialTimelineState),
);

export const selectTimelineState = createFeatureSelector<TimelineState>('processInstanceTimeline');
