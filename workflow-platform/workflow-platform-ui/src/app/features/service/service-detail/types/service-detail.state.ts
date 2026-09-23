import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ServiceDetailResponse, CredentialResponse, HealthCheckResponse, WorkerResponse } from '../../models/index';

export interface ServiceDetailState {
  status: OperationStatus;
  detail: ServiceDetailResponse | null;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
  credential: CredentialResponse | null;
  healthCheckResult: HealthCheckResponse | null;

  // Operational lists trong state
  activeWorkers: WorkerResponse[];
  workersStatus: OperationStatus;
  workersError: ApplicationError | null;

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
