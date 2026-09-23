import { createFeatureSelector } from '@ngrx/store';
﻿import { createReducer, on } from '@ngrx/store';
import { TopicListState, initialTopicListState } from '../types/topic-list.state';
import { TopicListActions } from './topic-list.action';

export const topicListReducer = createReducer(
  initialTopicListState,

  // Load
  on(TopicListActions.loadList, (state, { filter }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    filter: { ...state.filter, ...filter },
  })),
  on(TopicListActions.loadListSuccess, (state, { items, pagination }) => ({
    ...state,
    status: 'succeeded' as const,
    items: items,
    pagination: pagination,
  })), 
  on(TopicListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  // Filter
  on(TopicListActions.setFilter, (state, { filter }) => ({
    ...state,
    filter: { ...state.filter, ...filter, page: filter.page ?? 1 },
  })),
  on(TopicListActions.clearFilter, (state) => ({
    ...state,
    filter: initialTopicListState.filter,
  })),
  on(TopicListActions.setPage, (state, { page }) => ({
    ...state,
    filter: { ...state.filter, page },
  })),
  on(TopicListActions.setPageSize, (state, { pageSize }) => ({
    ...state,
    filter: { ...state.filter, pageSize, page: 1 },
  })),
  on(TopicListActions.setSearch, (state, { search }) => ({
    ...state,
    filter: { ...state.filter, search, page: 1 },
  })),

  // Update config
  on(TopicListActions.updateConfig, (state, { id }) => {
    const { [id]: _removedError, ...rowActionError } = state.rowActionError;
    return {
      ...state,
      rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' as const },
      rowActionError,
    };
  }),
  on(TopicListActions.updateConfigSuccess, (state, { id, response }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'succeeded' as const },
    items: state.items.map((it) => (it.id === id ? { ...it, ...response } : it)),
    detail: state.detail?.id === id ? { ...state.detail, ...response } : state.detail,
  })),
  on(TopicListActions.updateConfigFailure, (state, { id, error }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' as const },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  // Detail
  on(TopicListActions.loadTopicDetail, (state) => ({
    ...state,
    detailStatus: 'loading' as const,
    detailError: null,
  })),
  on(TopicListActions.loadTopicDetailSuccess, (state, { response }) => ({
    ...state,
    detailStatus: 'succeeded' as const,
    detail: response,
  })),
  on(TopicListActions.loadTopicDetailFailure, (state, { error }) => ({
    ...state,
    detailStatus: 'failed' as const,
    detailError: error,
  })),
  on(TopicListActions.clearTopicDetail, (state) => ({
    ...state,
    detailStatus: 'idle' as const,
    detail: null,
    detailError: null,
  })),

  // Config history
  on(TopicListActions.loadConfigHistory, (state) => ({
    ...state,
    configHistoryStatus: 'loading' as const,
    configHistoryError: null,
  })),
  on(TopicListActions.loadConfigHistorySuccess, (state, { id, entries }) => ({
    ...state,
    configHistoryStatus: 'succeeded' as const,
    configHistory: { ...state.configHistory, entries },
  })),
  on(TopicListActions.loadConfigHistoryFailure, (state, { error }) => ({
    ...state,
    configHistoryStatus: 'failed' as const,
    configHistoryError: error,
  })),
  on(TopicListActions.clearConfigHistory, (state) => ({
    ...state,
    configHistoryStatus: 'idle' as const,
    configHistory: {},
    configHistoryError: null,
  })),

  // Refresh, clear
  on(TopicListActions.refresh, (state) => ({ ...state, status: 'loading' as const })),
  on(TopicListActions.clearRowActionError, (state, { id }) => {
    const { [id]: _, ...rest } = state.rowActionError; // Sửa luôn chỗ này từ _ thành [id]: _ để xóa đúng error của id đó
    return { ...state, rowActionError: rest };
  }),
  on(TopicListActions.clearDetailError, (state) => ({
    ...state,
    detailError: null,
    detailStatus: state.detailStatus === 'failed' ? ('idle' as const) : state.detailStatus,
  })),
  on(TopicListActions.clearLoadError, (state) => ({
    ...state,
    error: null,
    status: state.status === 'failed' ? ('idle' as const) : state.status,
  })),
  on(TopicListActions.reset, () => ({ ...initialTopicListState })),
);

export const selectTopicListState = createFeatureSelector<TopicListState>('topicList');
