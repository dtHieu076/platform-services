import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ProcessPerformanceResponse, ServicePerformanceResponse } from '../../models';

export interface ReportsState {
  processPerformanceStatus: OperationStatus;
  processPerformance: ProcessPerformanceResponse[];
  processPerformanceError: ApplicationError | null;

  servicePerformanceStatus: OperationStatus;
  servicePerformance: ServicePerformanceResponse[];
  servicePerformanceError: ApplicationError | null;

  exportStatus: OperationStatus;
  exportResult: any | null;
  exportError: ApplicationError | null;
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
