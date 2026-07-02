import { createReducer, on } from '@ngrx/store';
import { ProcessDefinitionDetailState, initialProcessDefinitionDetailState } from '../types/process-definition-detail.state';
import { ProcessDefinitionDetailActions } from './process-definition-detail.action';

export const processDefinitionDetailReducer = createReducer(
  initialProcessDefinitionDetailState,
  on(ProcessDefinitionDetailActions.loadDetail, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ProcessDefinitionDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    detail: response,
  })),
  on(ProcessDefinitionDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ProcessDefinitionDetailActions.reset, () => ({
    ...initialProcessDefinitionDetailState,
  })),
);
