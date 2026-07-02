import { JobResponse, Pagination } from "../../../../core/api";

export interface TaskListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: JobResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialTaskListState: TaskListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
