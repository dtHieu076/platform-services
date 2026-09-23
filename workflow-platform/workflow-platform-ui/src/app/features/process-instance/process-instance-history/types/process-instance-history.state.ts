import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ProcessInstanceHistoryResponse } from '../../models';

export interface ProcessInstanceHistoryState {
  status: OperationStatus;
  history: ProcessInstanceHistoryResponse | null;
  error: ApplicationError | null;
}

export const initialProcessInstanceHistoryState: ProcessInstanceHistoryState = {
  status: 'idle',
  history: null,
  error: null,
};
