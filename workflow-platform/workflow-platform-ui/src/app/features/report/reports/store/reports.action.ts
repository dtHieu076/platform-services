import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { ExportReportRequest, ProcessPerformanceResponse, ServicePerformanceResponse } from '../../models';

export interface ProcessPerformanceFilter {
  processDefinitionId?: string;
  from?: string;
  to?: string;
}

export interface ServicePerformanceFilter {
  from?: string;
  to?: string;
}

export const ReportsActions = createActionGroup({
  source: "Reports",
  events: {
    "Load Process Performance": props<{ filter: ProcessPerformanceFilter }>(),
    "Load Process Performance Success": props<{ items: ProcessPerformanceResponse[] }>(),
    "Load Process Performance Failure": props<{ error: ApplicationError }>(),
    "Load Service Performance": props<{ filter: ServicePerformanceFilter }>(),
    "Load Service Performance Success": props<{ items: ServicePerformanceResponse[] }>(),
    "Load Service Performance Failure": props<{ error: ApplicationError }>(),
    "Export": props<{ request: ExportReportRequest }>(),
    "Export Success": props<{ result: Record<string, unknown> }>(),
    "Export Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
