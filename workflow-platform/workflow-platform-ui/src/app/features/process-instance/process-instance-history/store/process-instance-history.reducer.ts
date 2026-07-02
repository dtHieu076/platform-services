import { createReducer, on } from '@ngrx/store';
import { ProcessInstanceHistoryState, initialProcessInstanceHistoryState } from '../types/process-instance-history.state';
import { ProcessInstanceHistoryActions } from './process-instance-history.action';

export const processInstanceHistoryReducer = createReducer(
  initialProcessInstanceHistoryState,
  on(ProcessInstanceHistoryActions.loadHistory, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ProcessInstanceHistoryActions.loadHistorySuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    history: response,
  })),
  on(ProcessInstanceHistoryActions.loadHistoryFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ProcessInstanceHistoryActions.reset, () => ({
    ...initialProcessInstanceHistoryState,
  })),
);
