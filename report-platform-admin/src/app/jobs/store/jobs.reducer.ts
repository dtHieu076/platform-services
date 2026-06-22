import { createFeature, createReducer, on } from '@ngrx/store';
import { JobsActions } from './jobs.actions';
import { initialJobsState } from '../types/jobs.state';

export const jobsFeature = createFeature({
  name: 'jobs',
  reducer: createReducer(
    initialJobsState,
    on(JobsActions.loadJobs, (state) => ({ ...state, status: 'loading' as const })),
    on(JobsActions.loadJobsSuccess, (state, { jobs }) => ({ ...state, status: 'success' as const, jobs })),
    on(JobsActions.loadJobsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(JobsActions.forceCancelJobSuccess, (state, { jobId }) => ({
      ...state,
      jobs: state.jobs.map(j => j.id === jobId ? { ...j, status: 'CANCELLED' as const } : j)
    }))
  )
});
