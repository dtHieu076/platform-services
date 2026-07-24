import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseAuditLogResponse } from "../../../../core/api";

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
    "Load List Success": props<{ response: PageResponseAuditLogResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
