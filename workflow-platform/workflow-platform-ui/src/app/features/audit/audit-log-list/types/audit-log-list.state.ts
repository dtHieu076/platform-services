import { AuditLogResponse, Pagination } from "../../../../core/api";

export interface AuditLogListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: AuditLogResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialAuditLogListState: AuditLogListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
