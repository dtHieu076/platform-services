import { createFeatureSelector } from '@ngrx/store';
﻿import { createReducer, on } from '@ngrx/store';
import { TaskListState, initialTaskListState } from '../types/task-list.state';
import { TaskListActions } from './task-list.action';

export const taskListReducer = createReducer(
  initialTaskListState,

  on(TaskListActions.loadList, (state, { filter }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    filter: { ...state.filter, ...filter },
  })),
  on(TaskListActions.loadListSuccess, (state, { items, pagination }) => ({
    ...state,
    status: 'succeeded' as const,
    items: items,
    pagination: pagination,
  })), 
  on(TaskListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  on(TaskListActions.setView, (state, { view }) => ({
    ...state,
    view,
    filter: {
      ...state.filter,
      page: 1,
      status: view === 'active' ? ['pending', 'locked'] : ['completed', 'failed'],
    },
  })),

  on(TaskListActions.setFilter, (state, { filter }) => ({
    ...state,
    filter: { ...state.filter, ...filter, page: filter.page ?? 1 },
  })),
  on(TaskListActions.clearFilter, (state) => ({
    ...state,
    filter: {
      ...initialTaskListState.filter,
      status: state.view === 'active' ? ['pending', 'locked'] : ['completed', 'failed'],
    },
  })),
  on(TaskListActions.setPage, (state, { page }) => ({
    ...state,
    filter: { ...state.filter, page },
  })),
  on(TaskListActions.setPageSize, (state, { pageSize }) => ({
    ...state,
    filter: { ...state.filter, pageSize, page: 1 },
  })),
  on(TaskListActions.setSort, (state, { sortBy, sortDir }) => ({
    ...state,
    filter: { ...state.filter, sortBy, sortDir },
  })),

  on(TaskListActions.loadJobDetail, (state) => ({
    ...state,
    detailStatus: 'loading' as const,
    detailError: null,
  })),
  on(TaskListActions.loadJobDetailSuccess, (state, { response }) => ({
    ...state,
    detailStatus: 'succeeded' as const,
    detail: response,
  })),
  on(TaskListActions.loadJobDetailFailure, (state, { error }) => ({
    ...state,
    detailStatus: 'failed' as const,
    detailError: error,
  })),
  on(TaskListActions.clearJobDetail, (state) => ({
    ...state,
    detailStatus: 'idle' as const,
    detail: null,
    detailError: null,
  })),

  on(TaskListActions.refresh, (state) => ({ ...state, status: 'loading' as const })),
  on(TaskListActions.clearLoadError, (state) => ({
    ...state,
    error: null,
    status: state.status === 'failed' ? ('idle' as const) : state.status,
  })),
  on(TaskListActions.clearDetailError, (state) => ({
    ...state,
    detailError: null,
    detailStatus: state.detailStatus === 'failed' ? ('idle' as const) : state.detailStatus,
  })),
  on(TaskListActions.reset, () => ({ ...initialTaskListState })),
);

export const selectTaskListState = createFeatureSelector<TaskListState>('taskList');
