import { createReducer, on, createFeatureSelector } from '@ngrx/store';
import { WorkerListState, initialWorkerListState } from '../types/worker-list.state';
import { WorkerListActions } from './worker-list.action';

export const workerListReducer = createReducer(
    initialWorkerListState,

    // Load workers
    on(WorkerListActions.loadWorkers, (state, { filter }) => ({
        ...state,
        status: 'loading',
        error: null,
        filter: { ...state.filter, ...filter }
    })),

    on(WorkerListActions.loadWorkersSuccess, (state, { workers }) => ({
        ...state,
        status: 'succeeded',
        workers,
        error: null,
        lastLoadedAt: new Date().toISOString()
    })),

    on(WorkerListActions.loadWorkersFailure, (state, { error }) => ({
        ...state,
        status: 'failed',
        error
    })),

    // Filter management
    on(WorkerListActions.setFilter, (state, { filter }) => ({
        ...state,
        filter: { ...state.filter, ...filter }
    })),

    on(WorkerListActions.clearFilter, (state) => ({
        ...state,
        filter: {}
    })),

    // Auto-refresh
    on(WorkerListActions.toggleAutoRefresh, (state, { enabled }) => ({
        ...state,
        autoRefreshEnabled: enabled
    })),

    // Cleanup
    on(WorkerListActions.reset, () => ({ ...initialWorkerListState }))
);

export const selectWorkerListState = createFeatureSelector<WorkerListState>('workerList');
