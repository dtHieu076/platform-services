import { createReducer, on } from '@ngrx/store';
import { ProcessInstanceListState, initialProcessInstanceListState } from '../types/process-instance-list.state';
import { ProcessInstanceListActions } from './process-instance-list.action';

export const processInstanceListReducer = createReducer(
  initialProcessInstanceListState,
  on(ProcessInstanceListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ProcessInstanceListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(ProcessInstanceListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ProcessInstanceListActions.reset, () => ({
    ...initialProcessInstanceListState,
  })),
);
