import { createReducer, on } from '@ngrx/store';
import { BackgroundJobState, initialBackgroundJobState } from '../types/background-job.state';
import { BackgroundJobActions } from './background-job.action';

export const backgroundJobReducer = createReducer(
  initialBackgroundJobState,
  on(BackgroundJobActions.loadJob, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(BackgroundJobActions.loadJobSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    job: response,
  })),
  on(BackgroundJobActions.loadJobFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(BackgroundJobActions.reset, () => ({
    ...initialBackgroundJobState,
  })),
);
