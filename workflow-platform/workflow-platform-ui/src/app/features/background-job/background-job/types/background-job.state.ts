import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { BackgroundJobResponse } from '../../models/index';

export interface BackgroundJobState {
  status: OperationStatus;
  job: BackgroundJobResponse | null;
  error: ApplicationError | null;
}

export const initialBackgroundJobState: BackgroundJobState = {
  status: 'idle',
  job: null,
  error: null,
};
