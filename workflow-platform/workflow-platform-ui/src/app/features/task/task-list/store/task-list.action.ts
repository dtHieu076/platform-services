import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseJobResponse } from "../../../../core/api";

export interface TaskListFilter {
  page?: number;
  pageSize?: number;
  status?: string[];
  topicId?: string;
  processDefinitionId?: string;
  processInstanceId?: string;
  sortBy?: string;
  sortDir?: string;
}

export const TaskListActions = createActionGroup({
  source: "TaskList",
  events: {
    "Load List": props<{ filter: TaskListFilter }>(),
    "Load List Success": props<{ response: PageResponseJobResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
