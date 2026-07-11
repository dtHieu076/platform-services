import { createReducer, on } from '@ngrx/store';
import { ProcessInstanceHistoryState, initialProcessInstanceHistoryState } from '../types/process-instance-history.state';
import { ProcessInstanceHistoryActions } from './process-instance-history.action';

export const processInstanceHistoryReducer = createReducer(
  initialProcessInstanceHistoryState,

  // US-016: Load lịch sử thực thi đầy đủ
  on(ProcessInstanceHistoryActions.loadHistory, (state) => ({
    ...state,
    status: 'loading' as const,
    error: null,
  })),
  on(ProcessInstanceHistoryActions.loadHistorySuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded' as const,
    history: response,
  })),
  on(ProcessInstanceHistoryActions.loadHistoryFailure, (state, { error }) => ({
    ...state,
    status: 'failed' as const,
    error,
  })),

  on(ProcessInstanceHistoryActions.reset, () => ({ ...initialProcessInstanceHistoryState })),
);