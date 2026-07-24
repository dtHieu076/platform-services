import { ServiceDetailResponse, CredentialResponse, HealthCheckResponse, WorkerResponse } from '../../../../core/api';

export interface ServiceDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ServiceDetailResponse | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
  credential: CredentialResponse | null;
  healthCheckResult: HealthCheckResponse | null;

  // Operational lists trong state
  activeWorkers: WorkerResponse[];
  workersStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  workersError: any | null;

  lockedJobs: any[];
  healthCheckHistory: any[];
}

export const initialServiceDetailState: ServiceDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
  credential: null,
  healthCheckResult: null,
  activeWorkers: [],
  workersStatus: 'idle',
  workersError: null,
  lockedJobs: [],
  healthCheckHistory: []
};