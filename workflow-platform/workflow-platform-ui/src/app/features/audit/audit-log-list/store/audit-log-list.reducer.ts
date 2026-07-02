import { createReducer, on } from "@ngrx/store";
import { AuditLogListState, initialAuditLogListState } from "../types/audit-log-list.state";
import { AuditLogListActions } from "./audit-log-list.action";

export const auditLogListReducer = createReducer(
  initialAuditLogListState,
  on(AuditLogListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(AuditLogListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(AuditLogListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(AuditLogListActions.reset, () => ({
    ...initialAuditLogListState,
  })),
);
