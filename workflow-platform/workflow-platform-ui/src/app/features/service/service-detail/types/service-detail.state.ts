import { ServiceDetailResponse, CredentialResponse, HealthCheckResponse } from '../../../../core/api';

export interface ServiceDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ServiceDetailResponse | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
  credential: CredentialResponse | null;
  healthCheckResult: HealthCheckResponse | null;

  // P1 – Operational lists trong state (Gap D.2)
  activeWorkers: any[];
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
  lockedJobs: [],
  healthCheckHistory: []
};