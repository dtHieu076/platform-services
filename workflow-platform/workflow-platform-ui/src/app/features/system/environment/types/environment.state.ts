import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { EnvironmentResponse } from '../models';

export interface EnvironmentState {
  status: OperationStatus;
  environments: EnvironmentResponse[] | null;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

export const initialEnvironmentState: EnvironmentState = {
  status: 'idle',
  environments: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
