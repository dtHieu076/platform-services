import { Pagination } from "../../../../core/api";

export interface SystemLogsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: any[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialSystemLogsState: SystemLogsState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
