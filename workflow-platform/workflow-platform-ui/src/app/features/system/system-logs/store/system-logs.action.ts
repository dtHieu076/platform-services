import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";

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
    "Load List Success": props<{ items: Array<{ [key: string]: object; }>; pagination: Pagination | null }>(),
    "Load List Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
