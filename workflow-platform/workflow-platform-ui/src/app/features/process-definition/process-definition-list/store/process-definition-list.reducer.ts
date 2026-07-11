import { createReducer, on } from '@ngrx/store';
import { initialProcessDefinitionListState } from '../types/process-definition-list.state';
import { ProcessDefinitionListActions } from './process-definition-list.action';

export const processDefinitionListReducer = createReducer(
  initialProcessDefinitionListState,

  on(ProcessDefinitionListActions.loadList, (state, { filter }) => ({
    ...state,
    status: 'loading' as const,
    error: null,
    filter: { ...state.filter, ...filter },
  })),

  on(ProcessDefinitionListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded' as const,
    items: response.data || [],
    pagination: response.pagination || null,
  })),

  on(ProcessDefinitionListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  on(ProcessDefinitionListActions.setFilter, (state, { filter }) => ({
    ...state,
    filter: { ...state.filter, ...filter, page: filter.page ?? 1 },
  })),

  on(ProcessDefinitionListActions.clearFilter, (state) => ({
    ...state,
    filter: initialProcessDefinitionListState.filter,
  })),

  on(ProcessDefinitionListActions.setPage, (state, { page }) => ({
    ...state,
    filter: { ...state.filter, page },
  })),

  on(ProcessDefinitionListActions.setPageSize, (state, { pageSize }) => ({
    ...state,
    filter: { ...state.filter, pageSize, page: 1 },
  })),

  on(ProcessDefinitionListActions.setSearch, (state, { search }) => ({
    ...state,
    filter: { ...state.filter, search, page: 1 },
  })),

  on(ProcessDefinitionListActions.setSort, (state, { sortBy, sortDir }) => ({
    ...state,
    filter: { ...state.filter, sortBy, sortDir },
  })),

  on(ProcessDefinitionListActions.refresh, (state) => ({
    ...state,
    status: 'loading' as const,
  })),

  on(ProcessDefinitionListActions.reset, () => ({
    ...initialProcessDefinitionListState,
  })),
);