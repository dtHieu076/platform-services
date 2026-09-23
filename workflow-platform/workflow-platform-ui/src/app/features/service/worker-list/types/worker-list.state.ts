import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { WorkerResponse } from '../../models/index';

export interface WorkerListFilter {
    // Server-side filters — trigger reload từ backend
    serviceId?: string;
    topic?: string;
    environment?: string;
}

export interface WorkerListState {
    status: OperationStatus;
    workers: WorkerResponse[];
    error: ApplicationError | null;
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
