import { createReducer, on, createFeatureSelector } from '@ngrx/store';
import { BackgroundJobProgressActions } from './background-job-progress.action';
import { BackgroundJobProgressState, initialBackgroundJobProgressState } from '../types/background-job-progress.state';

const TERMINAL_STATUSES = ['completed', 'failed', 'cancelled'];

export const backgroundJobProgressReducer = createReducer(
    initialBackgroundJobProgressState,

    on(BackgroundJobProgressActions.startPolling, state => ({
        ...state,
        pollingStatus: 'polling' as const,
        pollError: null
    })),

    on(BackgroundJobProgressActions.pollTickSuccess, (state, { response }) => {
        const isFinished = TERMINAL_STATUSES.includes(response.status || '');
        return {
            ...state,
            job: response,
            pollingStatus: isFinished ? ('stopped' as const) : ('polling' as const),
            pollError: null
        };
    }),

    on(BackgroundJobProgressActions.pollTickFailure, (state, { error }) => ({
        ...state,
        pollError: error
    })),

    on(BackgroundJobProgressActions.cancelJob, state => ({
        ...state,
        cancelStatus: 'loading' as const,
        cancelError: null
    })),

    on(BackgroundJobProgressActions.cancelJobSuccess, state => ({
        ...state,
        cancelStatus: 'succeeded' as const
    })),

    on(BackgroundJobProgressActions.cancelJobFailure, (state, { error }) => ({
        ...state,
        cancelStatus: 'failed' as const,
        cancelError: error
    })),

    on(BackgroundJobProgressActions.stopPolling, state => ({
        ...state,
        pollingStatus: 'stopped' as const
    })),

    on(BackgroundJobProgressActions.reset, () => ({ ...initialBackgroundJobProgressState }))
);

export const selectBackgroundJobProgressState = createFeatureSelector<BackgroundJobProgressState>('backgroundJobProgress');
