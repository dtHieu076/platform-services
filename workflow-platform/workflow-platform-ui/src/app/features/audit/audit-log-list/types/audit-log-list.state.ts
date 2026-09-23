import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { AuditLogResponse } from '../../models';
import {Pagination} from '../../../../share/contracts/http';

export interface AuditLogListState {
  status: OperationStatus;
  items: AuditLogResponse[];
  pagination: Pagination | null;
  error: ApplicationError | null;
}

export const initialAuditLogListState: AuditLogListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
