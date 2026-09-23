import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import {Pagination} from '../../../../share/contracts/http';

export interface SystemLogsState {
  status: OperationStatus;
  items: any[];
  pagination: Pagination | null;
  error: ApplicationError | null;
}

export const initialSystemLogsState: SystemLogsState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
