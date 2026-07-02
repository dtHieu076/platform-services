import { createReducer, on } from "@ngrx/store";
import { TaskListState, initialTaskListState } from "../types/task-list.state";
import { TaskListActions } from "./task-list.action";

export const taskListReducer = createReducer(
  initialTaskListState,
  on(TaskListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(TaskListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(TaskListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(TaskListActions.reset, () => ({
    ...initialTaskListState,
  })),
);
