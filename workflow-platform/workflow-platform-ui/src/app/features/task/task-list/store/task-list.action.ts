import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { JobResponse } from '../../models';

export interface TaskListFilter {
  page?: number;
  pageSize?: number;
  status?: string[];
  topicId?: string;
  topicName?: string;
  processDefinitionId?: string;
  processInstanceId?: string;
  lockedByServiceId?: string;
  createdAfter?: string;
  createdBefore?: string;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

// Preset view: US-024 (active) hoặc US-032 (history)
export type TaskListView = 'active' | 'history';

// Response mở rộng cho GET /jobs/{id} (API chưa tồn tại)
export interface JobDetailResponse extends JobResponse {
  variables?: { [key: string]: object };
  errorStackTrace?: string;
  retryHistory?: Array<{
    attemptNumber: number;
    triedAt: string;
    errorMessage?: string;
    lockedByServiceName?: string;
  }>;
}

export const TaskListActions = createActionGroup({
  source: 'TaskList',
  events: {
    // Load (US-024, US-032)
    'Load List': props<{ filter: TaskListFilter }>(),
    'Load List Success': props<{ items: Array<JobResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    // View preset switching
    'Set View': props<{ view: TaskListView }>(),

    // Filter / pagination / sort
    'Set Filter': props<{ filter: Partial<TaskListFilter> }>(),
    'Clear Filter': emptyProps(),
    'Set Page': props<{ page: number }>(),
    'Set Page Size': props<{ pageSize: number }>(),
    'Set Sort': props<{ sortBy: string; sortDir: 'asc' | 'desc' }>(),

    // Job detail (API chưa tồn tại)
    'Load Job Detail': props<{ id: string }>(),
    'Load Job Detail Success': props<{ response: JobDetailResponse }>(),
    'Load Job Detail Failure': props<{ error: ApplicationError }>(),
    'Clear Job Detail': emptyProps(),

    // Refresh, reset
    'Refresh': emptyProps(),
    'Clear Load Error': emptyProps(),
    'Clear Detail Error': emptyProps(),
    'Reset': emptyProps(),
  },
});
