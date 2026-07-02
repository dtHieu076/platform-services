import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseMapStringObject } from "../../../../core/api";

export interface SystemLogFilter {
  page?: number;
  pageSize?: number;
  level?: string;
  module?: string;
  search?: string;
  from?: string;
  to?: string;
}

export const SystemLogsActions = createActionGroup({
  source: "SystemLogs",
  events: {
    "Load List": props<{ filter: SystemLogFilter }>(),
    "Load List Success": props<{ response: PageResponseMapStringObject }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
