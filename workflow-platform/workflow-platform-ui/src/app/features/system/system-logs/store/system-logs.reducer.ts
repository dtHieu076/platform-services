import { createReducer, on } from "@ngrx/store";
import { SystemLogsState, initialSystemLogsState } from "../types/system-logs.state";
import { SystemLogsActions } from "./system-logs.action";

export const systemLogsReducer = createReducer(
  initialSystemLogsState,
  on(SystemLogsActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(SystemLogsActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(SystemLogsActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(SystemLogsActions.reset, () => ({
    ...initialSystemLogsState,
  })),
);
