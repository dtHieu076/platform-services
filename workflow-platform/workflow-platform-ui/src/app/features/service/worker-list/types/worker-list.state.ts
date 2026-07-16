import { WorkerResponse } from '../../../../core/api';

export interface WorkerListFilter {
    // Server-side filters — trigger reload từ backend
    serviceId?: string;
    topic?: string;
    environment?: string;
}

export interface WorkerListState {
    status: 'idle' | 'loading' | 'succeeded' | 'failed';
    workers: WorkerResponse[];
    error: any | null;
    filter: WorkerListFilter;
    autoRefreshEnabled: boolean;
    autoRefreshIntervalMs: number;
    lastLoadedAt: string | null;
}

export const initialWorkerListState: WorkerListState = {
    status: 'idle',
    workers: [],
    error: null,
    filter: {},
    autoRefreshEnabled: false,
    autoRefreshIntervalMs: 30000,
    lastLoadedAt: null
};
