import { createReducer, on } from "@ngrx/store";
import { ReportsState, initialReportsState } from "../types/reports.state";
import { ReportsActions } from "./reports.action";

export const reportsReducer = createReducer(
  initialReportsState,
  on(ReportsActions.loadProcessPerformance, (state) => ({
    ...state,
    processPerformanceStatus: "loading",
    processPerformanceError: null,
  })),
  on(ReportsActions.loadProcessPerformanceSuccess, (state, { items }) => ({
    ...state,
    processPerformanceStatus: "succeeded",
    processPerformance: items,
  })),
  on(ReportsActions.loadProcessPerformanceFailure, (state, { error }) => ({
    ...state,
    processPerformanceStatus: "failed",
    processPerformanceError: error,
  })),
  on(ReportsActions.loadServicePerformance, (state) => ({
    ...state,
    servicePerformanceStatus: "loading",
    servicePerformanceError: null,
  })),
  on(ReportsActions.loadServicePerformanceSuccess, (state, { items }) => ({
    ...state,
    servicePerformanceStatus: "succeeded",
    servicePerformance: items,
  })),
  on(ReportsActions.loadServicePerformanceFailure, (state, { error }) => ({
    ...state,
    servicePerformanceStatus: "failed",
    servicePerformanceError: error,
  })),
  on(ReportsActions.export, (state) => ({
    ...state,
    exportStatus: "loading",
    exportError: null,
  })),
  on(ReportsActions.exportSuccess, (state, { result }) => ({
    ...state,
    exportStatus: "succeeded",
    exportResult: result,
  })),
  on(ReportsActions.exportFailure, (state, { error }) => ({
    ...state,
    exportStatus: "failed",
    exportError: error,
  })),
  on(ReportsActions.reset, () => ({
    ...initialReportsState,
  })),
);
