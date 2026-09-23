import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { BackgroundJobResponse, IncidentDetailResponse, IncidentListItemResponse } from '../../models/incident.models';

export interface IncidentListFilter {
  page?: number;
  pageSize?: number;
  status?: string;
  processDefinitionId?: string;
  topicId?: string;
  incidentType?: string;
  createdAfter?: string;
  createdBefore?: string;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

export interface IncidentStatsResponse {
  totalOpen: number;
  totalResolved: number;
  byType: Array<{ incidentType: string; count: number }>;
  byTopic: Array<{ topicId: string; topicName: string; count: number }>;
  byProcess: Array<{ processDefinitionId: string; processName: string; count: number }>;
}

export const IncidentListActions = createActionGroup({
  source: 'IncidentList',
  events: {
    // Load list (US-020)
    'Load List': props<{ filter: IncidentListFilter }>(),
    'Load List Success': props<{ items: Array<IncidentListItemResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    // Filter, pagination, sort
    'Set Filter': props<{ filter: Partial<IncidentListFilter> }>(),
    'Clear Filter': emptyProps(),
    'Set Page': props<{ page: number }>(),
    'Set Page Size': props<{ pageSize: number }>(),
    'Set Sort': props<{ sortBy: string; sortDir: 'asc' | 'desc' }>(),
    'Set Search': props<{ search: string }>(),

    // Quick retry from row (US-022)
    'Quick Retry': props<{ id: string; note?: string }>(),
    'Quick Retry Success': props<{ id: string }>(),
    'Quick Retry Failure': props<{ id: string; error: ApplicationError }>(),

    // Quick resolve from row (US-024)
    'Quick Resolve': props<{ id: string; resolutionNote: string }>(),
    'Quick Resolve Success': props<{ id: string; response: IncidentDetailResponse }>(),
    'Quick Resolve Failure': props<{ id: string; error: ApplicationError }>(),

    // Bulk retry (US-023) — sync nếu ≤100, async job nếu >100
    'Bulk Retry': props<{ filter: IncidentListFilter; note?: string }>(),
    'Bulk Retry Success': props<{ result: any }>(),
    'Bulk Retry Failure': props<{ error: ApplicationError }>(),

    // Poll background job cho bulk retry async (US-023 scenario 2)
    'Poll Background Job': props<{ jobId: string }>(),
    'Poll Background Job Success': props<{ response: BackgroundJobResponse }>(),
    'Poll Background Job Failure': props<{ error: ApplicationError }>(),
    'Stop Polling Background Job': emptyProps(),

    // Load stats cho dashboard mini (US-020) — API chưa có
    'Load Stats': emptyProps(),
    'Load Stats Success': props<{ response: IncidentStatsResponse }>(),
    'Load Stats Failure': props<{ error: ApplicationError }>(),

    // Row selection cho bulk action UI
    'Toggle Row Selection': props<{ id: string }>(),
    'Select All Rows': emptyProps(),
    'Clear Row Selection': emptyProps(),

    // Refresh, reset, clear errors
    'Refresh': emptyProps(),
    'Clear Action Error': emptyProps(),
    'Clear Row Action Error': props<{ id: string }>(),
    'Clear Bulk Action Result': emptyProps(),
    'Reset': emptyProps(),
  },
});
