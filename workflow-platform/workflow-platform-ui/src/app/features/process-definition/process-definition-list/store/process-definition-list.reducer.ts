import { createReducer, on } from '@ngrx/store';
import { ProcessDefinitionListState, initialProcessDefinitionListState } from '../types/process-definition-list.state';
import { ProcessDefinitionListActions } from './process-definition-list.action';

export const processDefinitionListReducer = createReducer(
  initialProcessDefinitionListState,
  on(ProcessDefinitionListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ProcessDefinitionListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(ProcessDefinitionListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ProcessDefinitionListActions.reset, () => ({
    ...initialProcessDefinitionListState,
  })),
);
