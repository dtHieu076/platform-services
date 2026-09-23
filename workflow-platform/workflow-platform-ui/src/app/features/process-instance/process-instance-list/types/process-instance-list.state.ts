import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ProcessInstanceListItemResponse } from '../../models';
import {Pagination} from '../../../../share/contracts/http';
import {
  ProcessInstanceListFilter,
  ProcessDefinitionOption,
  ServiceOption,
  BackgroundJobStatus,
} from '../store/process-instance-list.action';

// ============================================================================
// Sub-state slices — tách rời để tránh xung đột giữa các action ghi
// ============================================================================

/** Trạng thái tải danh sách chính (US-012) */
export interface ListLoadState {
  status: OperationStatus;
  items: ProcessInstanceListItemResponse[];
  pagination: Pagination | null;
  error: ApplicationError | null;
}

/** Điều khiển pagination & sort ở FE (US-012/S1, S7) */
export interface ListControls {
  currentPage: number;
  pageSize: number;   // 10 | 20 | 50 | 100
  sortBy: string;
  sortDir: 'asc' | 'desc';
}

/** Dữ liệu phụ trợ cho autocomplete / filter dropdown */
export interface ListLookupState {
  // US-011 MỚI + US-012: autocomplete processKey
  processDefinitions: ProcessDefinitionOption[];
  processDefinitionsStatus: OperationStatus;
  processDefinitionsError: ApplicationError | null;

  // US-012/S5 MỚI: dropdown Service
  services: ServiceOption[];
  servicesStatus: OperationStatus;
  servicesError: ApplicationError | null;

  // US-011 MỚI: cache kết quả check tồn tại processKey theo blur
  processKeyExistsCache: Record<string, boolean>;
  processKeyExistsCheckingKey: string | null;
  processKeyExistsError: ApplicationError | null;
}

/** Trạng thái modal Start Instance (US-011) */
export interface StartInstanceUiState {
  modalOpen: boolean;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
  lastCreatedInstanceId: string | null;
}

/** Trạng thái modal Bulk Terminate (US-015 Mở rộng) */
export interface BulkTerminateUiState {
  modalOpen: boolean;

  // Preview matchedCount trước khi xác nhận
  previewStatus: OperationStatus;
  previewMatchedCount: number | null;
  previewError: ApplicationError | null;

  // Submit bulk terminate
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;

  // Kết quả sync mode
  syncResult: {
    matchedCount: number;
    affectedCount: number;
    failedCount: number;
  } | null;

  // Trigger cho async mode (mở tracking modal)
  asyncBackgroundJobId: string | null;
}

/** Trạng thái modal Tracking async bulk job (US-015 MR/S2) */
export interface BulkTrackingUiState {
  modalOpen: boolean;
  backgroundJobId: string | null;
  polling: boolean;
  jobStatus: BackgroundJobStatus | null;
  matchedCount: number;
  affectedCount: number;
  failedCount: number;
  progress: number;              // 0..100
  errorMessage: string | null;
  pollError: ApplicationError | null;

  // Trạng thái tải log CSV chi tiết
  downloadLogStatus: OperationStatus;
  downloadLogError: ApplicationError | null;
}

/** Trạng thái export CSV danh sách (Mục 2.1.A MỚI) */
export interface ExportCsvUiState {
  status: OperationStatus;
  error: ApplicationError | null;
  lastFileName: string | null;
}

// ============================================================================
// ROOT STATE
// ============================================================================

export interface ProcessInstanceListState {
  list: ListLoadState;
  controls: ListControls;
  lastFilter: ProcessInstanceListFilter | null;

  lookup: ListLookupState;

  startInstance: StartInstanceUiState;
  bulkTerminate: BulkTerminateUiState;
  bulkTracking: BulkTrackingUiState;
  exportCsv: ExportCsvUiState;
}

// ============================================================================
// INITIAL STATE
// ============================================================================

export const initialProcessInstanceListState: ProcessInstanceListState = {
  list: {
    status: 'idle',
    items: [],
    pagination: null,
    error: null,
  },
  controls: {
    currentPage: 1,
    pageSize: 20,
    sortBy: 'startTime',
    sortDir: 'desc',
  },
  lastFilter: null,

  lookup: {
    processDefinitions: [],
    processDefinitionsStatus: 'idle',
    processDefinitionsError: null,

    services: [],
    servicesStatus: 'idle',
    servicesError: null,

    processKeyExistsCache: {},
    processKeyExistsCheckingKey: null,
    processKeyExistsError: null,
  },

  startInstance: {
    modalOpen: false,
    actionStatus: 'idle',
    actionError: null,
    lastCreatedInstanceId: null,
  },

  bulkTerminate: {
    modalOpen: false,

    previewStatus: 'idle',
    previewMatchedCount: null,
    previewError: null,

    actionStatus: 'idle',
    actionError: null,

    syncResult: null,
    asyncBackgroundJobId: null,
  },

  bulkTracking: {
    modalOpen: false,
    backgroundJobId: null,
    polling: false,
    jobStatus: null,
    matchedCount: 0,
    affectedCount: 0,
    failedCount: 0,
    progress: 0,
    errorMessage: null,
    pollError: null,

    downloadLogStatus: 'idle',
    downloadLogError: null,
  },

  exportCsv: {
    status: 'idle',
    error: null,
    lastFileName: null,
  },
};
