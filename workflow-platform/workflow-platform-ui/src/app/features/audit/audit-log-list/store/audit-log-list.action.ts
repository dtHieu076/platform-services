import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { AuditLogResponse } from '../../models';

export interface AuditLogFilter {
  page?: number;
  pageSize?: number;
  actorUserId?: string;
  action?: string;
  resourceType?: string;
  createdAfter?: string;
  createdBefore?: string;
}

export const AuditLogListActions = createActionGroup({
  source: "AuditLogList",
  events: {
    "Load List": props<{ filter: AuditLogFilter }>(),
    "Load List Success": props<{ items: Array<AuditLogResponse>; pagination: Pagination | null }>(),
    "Load List Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
