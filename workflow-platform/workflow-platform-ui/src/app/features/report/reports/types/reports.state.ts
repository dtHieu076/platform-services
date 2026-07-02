import {
  ProcessPerformanceResponse,
  ServicePerformanceResponse
} from "../../../../core/api";

export interface ReportsState {
  processPerformanceStatus: "idle" | "loading" | "succeeded" | "failed";
  processPerformance: ProcessPerformanceResponse[];
  processPerformanceError: any | null;

  servicePerformanceStatus: "idle" | "loading" | "succeeded" | "failed";
  servicePerformance: ServicePerformanceResponse[];
  servicePerformanceError: any | null;

  exportStatus: "idle" | "loading" | "succeeded" | "failed";
  exportResult: any | null;
  exportError: any | null;
}

export const initialReportsState: ReportsState = {
  processPerformanceStatus: "idle",
  processPerformance: [],
  processPerformanceError: null,
  servicePerformanceStatus: "idle",
  servicePerformance: [],
  servicePerformanceError: null,
  exportStatus: "idle",
  exportResult: null,
  exportError: null,
};
