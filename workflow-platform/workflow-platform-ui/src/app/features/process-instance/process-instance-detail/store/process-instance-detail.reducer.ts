import { createReducer, on } from '@ngrx/store';
import { ProcessInstanceDetailState, initialProcessInstanceDetailState } from '../types/process-instance-detail.state';
import { ProcessInstanceDetailActions } from './process-instance-detail.action';

export const processInstanceDetailReducer = createReducer(
  initialProcessInstanceDetailState,
  on(ProcessInstanceDetailActions.loadDetail, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(ProcessInstanceDetailActions.loadDetailSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    detail: response,
  })),
  on(ProcessInstanceDetailActions.loadDetailFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ProcessInstanceDetailActions.terminate, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ProcessInstanceDetailActions.terminateSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: response,
  })),
  on(ProcessInstanceDetailActions.terminateFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ProcessInstanceDetailActions.suspend, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ProcessInstanceDetailActions.suspendSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: response,
  })),
  on(ProcessInstanceDetailActions.suspendFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ProcessInstanceDetailActions.resume, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ProcessInstanceDetailActions.resumeSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    detail: response,
  })),
  on(ProcessInstanceDetailActions.resumeFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ProcessInstanceDetailActions.updateVariable, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ProcessInstanceDetailActions.updateVariableSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ProcessInstanceDetailActions.updateVariableFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ProcessInstanceDetailActions.moveToken, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(ProcessInstanceDetailActions.moveTokenSuccess, (state) => ({
    ...state,
    actionStatus: 'succeeded',
  })),
  on(ProcessInstanceDetailActions.moveTokenFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(ProcessInstanceDetailActions.reset, () => ({
    ...initialProcessInstanceDetailState,
  })),
);
