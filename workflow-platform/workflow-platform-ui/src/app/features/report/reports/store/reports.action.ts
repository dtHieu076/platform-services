import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  ApiResponseListProcessPerformanceResponse,
  ApiResponseListServicePerformanceResponse,
  ApiResponseMapStringObject,
  ExportReportRequest
} from "../../../../core/api";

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
    "Load Process Performance Success": props<{ response: ApiResponseListProcessPerformanceResponse }>(),
    "Load Process Performance Failure": props<{ error: any }>(),
    "Load Service Performance": props<{ filter: ServicePerformanceFilter }>(),
    "Load Service Performance Success": props<{ response: ApiResponseListServicePerformanceResponse }>(),
    "Load Service Performance Failure": props<{ error: any }>(),
    "Export": props<{ request: ExportReportRequest }>(),
    "Export Success": props<{ response: ApiResponseMapStringObject }>(),
    "Export Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
