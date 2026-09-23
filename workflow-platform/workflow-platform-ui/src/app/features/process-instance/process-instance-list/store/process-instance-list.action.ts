import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessInstanceResponse, StartProcessInstanceRequest, ProcessInstanceListItemResponse } from '../../models';

// ============================================================================
// PAYLOAD TYPES
// ============================================================================

// US-012: Filter danh sách process instance
export interface ProcessInstanceListFilter {
  page?: number;
  pageSize?: number;
  status?: string[];
  processDefinitionId?: string;
  processKey?: string;
  businessKey?: string;
  startedByServiceId?: string;
  startedAfter?: string;
  startedBefore?: string;
  hasIncident?: boolean;
  sortBy?: string;
  sortDir?: string;
}

// US-011 MỚI: option cho autocomplete processKey
export interface ProcessDefinitionOption {
  processDefinitionId: string;
  processKey: string;
  processName: string;
  latestVersion: number;
  ownerTeamName?: string;
}

// US-012/S5 MỚI: option cho dropdown "Khởi tạo bởi Service"
export interface ServiceOption {
  serviceId: string;
  serviceName: string;
  displayName?: string;
}

// US-015 MR/S2: trạng thái background job cho tracking modal
export type BackgroundJobStatus = 'queued' | 'running' | 'completed' | 'failed';

// ============================================================================
// ACTIONS
// ============================================================================

export const ProcessInstanceListActions = createActionGroup({
  source: 'ProcessInstanceList',
  events: {
    // ------------------------------------------------------------------------
    // US-012: Load & Filter danh sách
    // ------------------------------------------------------------------------
    'Load List': props<{ filter: ProcessInstanceListFilter }>(),
    'Load List Success': props<{ items: Array<ProcessInstanceListItemResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    // US-012: Reload lại danh sách với filter đã lưu trong state
    'Refresh List': emptyProps(),

    // US-012: Điều khiển pagination & sort
    'Change Page': props<{ page: number }>(),
    'Change Page Size': props<{ pageSize: number }>(),
    'Change Sort': props<{ sortBy: string; sortDir: 'asc' | 'desc' }>(),

    // US-012: Áp dụng / Reset filter (button Apply / Reset trên FilterBar)
    'Apply Filter': props<{ filter: ProcessInstanceListFilter }>(),
    'Reset Filter': emptyProps(),

    // ------------------------------------------------------------------------
    // US-011 / US-012: Load dữ liệu phụ trợ cho filter & modal
    // ------------------------------------------------------------------------
    // US-011 MỚI + US-012: autocomplete processKey (chỉ active definition)
    'Load Active Process Definitions': emptyProps(),
    'Load Active Process Definitions Success': props<{ items: ProcessDefinitionOption[] }>(),
    'Load Active Process Definitions Failure': props<{ error: ApplicationError }>(),

    // US-012/S5 MỚI: dropdown "Khởi tạo bởi Service"
    'Load Active Services': emptyProps(),
    'Load Active Services Success': props<{ items: ServiceOption[] }>(),
    'Load Active Services Failure': props<{ error: ApplicationError }>(),

    // US-011 MỚI: blur validate processKey có tồn tại
    'Check Process Key Exists': props<{ processKey: string }>(),
    'Check Process Key Exists Success': props<{ processKey: string; exists: boolean }>(),
    'Check Process Key Exists Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // US-011: Start Instance
    // ------------------------------------------------------------------------
    'Open Start Modal': emptyProps(),
    'Close Start Modal': emptyProps(),

    'Start Instance': props<{ request: StartProcessInstanceRequest }>(),
    'Start Instance Success': props<{ response: ProcessInstanceResponse }>(),
    'Start Instance Failure': props<{ error: ApplicationError }>(),

    // Clear actionStatus/actionError riêng cho Start (tránh xung đột với Bulk)
    'Reset Start Action': emptyProps(),

    // ------------------------------------------------------------------------
    // US-015 Mở rộng: Bulk Terminate
    // ------------------------------------------------------------------------
    'Open Bulk Terminate Modal': emptyProps(),
    'Close Bulk Terminate Modal': emptyProps(),

    // US-015 MR/S1 MỚI: preview matchedCount trước khi xác nhận
    'Preview Bulk Terminate Match Count': props<{ filter: ProcessInstanceListFilter }>(),
    'Preview Bulk Terminate Match Count Success': props<{ matchedCount: number }>(),
    'Preview Bulk Terminate Match Count Failure': props<{ error: ApplicationError }>(),

    // US-015 MR: submit bulk terminate. matchedCount gửi kèm để BE double-check (chống race).
    'Bulk Terminate': props<{
      filter: ProcessInstanceListFilter;
      reason: string;
      confirm: boolean;
      matchedCount: number;
    }>(),
    // US-015 MR/S1: sync mode (matched ≤ 100)
    'Bulk Terminate Sync Success': props<{
      matchedCount: number;
      affectedCount: number;
      failedCount: number;
    }>(),
    // US-015 MR/S2: async mode (matched > 100) → cần polling background job
    'Bulk Terminate Async Accepted': props<{
      matchedCount: number;
      backgroundJobId: string;
    }>(),
    'Bulk Terminate Failure': props<{ error: ApplicationError }>(),

    'Reset Bulk Terminate Action': emptyProps(),

    // ------------------------------------------------------------------------
    // US-015 MR/S2: Bulk Terminate Tracking Modal (async)
    // ------------------------------------------------------------------------
    'Open Bulk Tracking Modal': props<{ backgroundJobId: string }>(),
    'Close Bulk Tracking Modal': emptyProps(),

    'Start Polling Background Job': props<{ backgroundJobId: string; intervalMs: number }>(),
    'Stop Polling Background Job': emptyProps(),

    'Poll Background Job': props<{ backgroundJobId: string }>(),
    'Poll Background Job Success': props<{
      backgroundJobId: string;
      status: BackgroundJobStatus;
      matchedCount: number;
      affectedCount: number;
      failedCount: number;
      progress: number;
      errorMessage?: string;
    }>(),
    'Poll Background Job Failure': props<{ error: ApplicationError }>(),

    // Tải log CSV chi tiết của bulk job
    'Download Bulk Job Log': props<{ backgroundJobId: string }>(),
    'Download Bulk Job Log Success': props<{ fileName: string }>(),
    'Download Bulk Job Log Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // Mục 2.1.A MỚI: Export CSV danh sách instance
    // ------------------------------------------------------------------------
    'Export List CSV': props<{ filter: ProcessInstanceListFilter }>(),
    'Export List CSV Success': props<{ fileName: string }>(),
    'Export List CSV Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // Reset state
    // ------------------------------------------------------------------------
    'Reset': emptyProps(),
  },
});
