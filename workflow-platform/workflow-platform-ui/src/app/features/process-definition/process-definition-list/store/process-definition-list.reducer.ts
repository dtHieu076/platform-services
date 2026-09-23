import {
    createFeatureSelector,
    createReducer,
    on,
} from '@ngrx/store';

import {
    initialProcessDefinitionListState,
    ProcessDefinitionListState,
} from '../types/process-definition-list.state';

import { ProcessDefinitionListActions } from './process-definition-list.action';

export const processDefinitionListReducer = createReducer(
  initialProcessDefinitionListState,

    on(
        ProcessDefinitionListActions.loadList,
        (state, { filter }): ProcessDefinitionListState => ({
            ...state,
        status: 'loading',
        error: null,
          filter,
      })
  ),

    on(
        ProcessDefinitionListActions.loadListSuccess,
        (state, { items, pagination }): ProcessDefinitionListState => ({
            ...state,
          status: 'succeeded',
          items,
          pagination,
          error: null,
      })
  ),

    on(
        ProcessDefinitionListActions.loadListFailure,
        (state, { error }): ProcessDefinitionListState => ({
            ...state,
        status: 'failed',
        error,
      })
  ),

    on(
        ProcessDefinitionListActions.setFilter,
        (state, { filter }): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...state.filter,
              ...filter,
              page: 1,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.clearFilter,
        (state): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...initialProcessDefinitionListState.filter,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.setPage,
        (state, { page }): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...state.filter,
              page,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.setPageSize,
        (state, { pageSize }): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...state.filter,
              pageSize,
              page: 1,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.setSearch,
        (state, { search }): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...state.filter,
              search,
              page: 1,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.setSort,
        (state, { sortBy, sortDir }): ProcessDefinitionListState => ({
            ...state,
          filter: {
              ...state.filter,
              sortBy,
              sortDir,
              page: 1,
          },
      })
  ),

    on(
        ProcessDefinitionListActions.refresh,
        (state): ProcessDefinitionListState => ({
            ...state,
          status: 'loading',
          error: null,
      })
  ),

    on(
        ProcessDefinitionListActions.reset,
        (): ProcessDefinitionListState => ({
            ...initialProcessDefinitionListState,
          filter: {
              ...initialProcessDefinitionListState.filter,
          },
      })
  )
);

export const selectProcessDefinitionListState =
    createFeatureSelector<ProcessDefinitionListState>(
        'processDefinitionList'
    );