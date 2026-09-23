import { createFeatureSelector } from '@ngrx/store';
﻿import { createReducer, on } from '@ngrx/store';
import { IncidentListState, initialIncidentListState } from '../types/incident-list.state';
import { IncidentListActions } from './incident-list.action';

export const incidentListReducer = createReducer(
  initialIncidentListState,

  // Load
  on(IncidentListActions.loadList, (state, { filter }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    filter: { ...state.filter, ...filter },
  })),
  on(IncidentListActions.loadListSuccess, (state, { items, pagination }) => ({
    ...state,
    status: 'succeeded' as const,
    items: items,
    pagination: pagination,
  })), 
  on(IncidentListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  // Filter / pagination / sort
  on(IncidentListActions.setFilter, (state, { filter }) => ({
    ...state,
    filter: { ...state.filter, ...filter, page: filter.page ?? 1 },
  })),
  on(IncidentListActions.clearFilter, (state) => ({
    ...state,
    filter: initialIncidentListState.filter,
  })),
  on(IncidentListActions.setPage, (state, { page }) => ({
    ...state,
    filter: { ...state.filter, page },
  })),
  on(IncidentListActions.setPageSize, (state, { pageSize }) => ({
    ...state,
    filter: { ...state.filter, pageSize, page: 1 },
  })),
  on(IncidentListActions.setSort, (state, { sortBy, sortDir }) => ({
    ...state,
    filter: { ...state.filter, sortBy, sortDir },
  })),
  on(IncidentListActions.setSearch, (state, { search }) => ({
    ...state,
    filter: { ...state.filter, search, page: 1 }, // Thêm gán search vào state filter
  })),

  // Quick retry
  on(IncidentListActions.quickRetry, (state, { id }) => {
    const { [id]: _removedError, ...rowActionError } = state.rowActionError;
    return {
      ...state,
      rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' as const },
      rowActionError,
    };
  }),
  on(IncidentListActions.quickRetrySuccess, (state, { id }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'succeeded' as const },
  })),
  on(IncidentListActions.quickRetryFailure, (state, { id, error }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' as const },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  // Quick resolve
  on(IncidentListActions.quickResolve, (state, { id }) => {
    const { [id]: _removedError, ...rowActionError } = state.rowActionError;
    return {
      ...state,
      rowActionStatus: { ...state.rowActionStatus, [id]: 'loading' as const },
      rowActionError,
    };
  }),
  on(IncidentListActions.quickResolveSuccess, (state, { id, response }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'succeeded' as const },
    items: state.items.map((it) =>
      it.id === id
        ? { ...it, status: response.status ?? 'resolved', resolvedAt: response.resolvedAt }
        : it,
    ),
  })),
  on(IncidentListActions.quickResolveFailure, (state, { id, error }) => ({
    ...state,
    rowActionStatus: { ...state.rowActionStatus, [id]: 'failed' as const },
    rowActionError: { ...state.rowActionError, [id]: error },
  })),

  // Bulk retry
  on(IncidentListActions.bulkRetry, (state) => ({
    ...state,
    bulkActionStatus: 'loading' as const,
    bulkActionError: null,
    bulkActionResult: null,
    bulkActionJobId: null,
    bulkActionJob: null,
  })),
  on(IncidentListActions.bulkRetrySuccess, (state, { result }) => ({
    ...state,
    bulkActionStatus: 'succeeded' as const,
    bulkActionResult: result,
    bulkActionJobId: (result as any)?.jobId ?? null,
  })),
  on(IncidentListActions.bulkRetryFailure, (state, { error }) => ({
    ...state,
    bulkActionStatus: 'failed' as const,
    bulkActionError: error,
  })),

  // Poll background job
  on(IncidentListActions.pollBackgroundJobSuccess, (state, { response }) => {
    const done = response?.status === 'completed' || response?.status === 'failed';
    return {
      ...state,
      bulkActionJob: response,
      bulkActionJobId: done ? null : state.bulkActionJobId,
    };
  }),
  on(IncidentListActions.pollBackgroundJobFailure, (state, { error }) => ({
    ...state,
    bulkActionError: error,
  })),
  on(IncidentListActions.stopPollingBackgroundJob, (state) => ({
    ...state,
    bulkActionJobId: null,
  })),

  // Stats
  on(IncidentListActions.loadStats, (state) => ({
    ...state,
    statsStatus: 'loading' as const,
    statsError: null,
  })),
  on(IncidentListActions.loadStatsSuccess, (state, { response }) => ({
    ...state,
    statsStatus: 'succeeded' as const,
    stats: response,
  })),
  on(IncidentListActions.loadStatsFailure, (state, { error }) => ({
    ...state,
    statsStatus: 'failed' as const,
    statsError: error,
  })),

  // Selection
  on(IncidentListActions.toggleRowSelection, (state, { id }) => ({
    ...state,
    selectedIds: state.selectedIds.includes(id)
      ? state.selectedIds.filter((x) => x !== id)
      : [...state.selectedIds, id],
  })),
  on(IncidentListActions.selectAllRows, (state) => ({
    ...state,
    selectedIds: state.items.map((i) => i.id!).filter(Boolean),
  })),
  on(IncidentListActions.clearRowSelection, (state) => ({
    ...state,
    selectedIds: [],
  })),

  // Refresh, clear, reset
  on(IncidentListActions.refresh, (state) => ({ ...state, status: 'loading' as const })),
  on(IncidentListActions.clearActionError, (state) => ({
    ...state,
    bulkActionError: null,
  })),
  on(IncidentListActions.clearRowActionError, (state, { id }) => {
    const { [id]: _, ...rest } = state.rowActionError;
    return { ...state, rowActionError: rest };
  }),
  on(IncidentListActions.clearBulkActionResult, (state) => ({
    ...state,
    bulkActionStatus: 'idle' as const,
    bulkActionResult: null,
    bulkActionJobId: null,
    bulkActionJob: null,
  })),
  on(IncidentListActions.reset, () => ({ ...initialIncidentListState })),
);

export const selectIncidentListState = createFeatureSelector<IncidentListState>('incidentList');
