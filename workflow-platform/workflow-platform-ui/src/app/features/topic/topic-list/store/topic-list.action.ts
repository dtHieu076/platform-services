import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { TopicResponse, UpdateTopicConfigRequest } from '../../models';

export interface TopicListFilter {
  page?: number;
  pageSize?: number;
  search?: string;
  ownerTeamId?: string;
}

// Detail response mở rộng cho GET /topics/{id} (API chưa tồn tại)
export interface TopicDetailResponse extends TopicResponse {
  ownerTeamId?: string;
  retryBackoffStrategy?: string;
  retryInitialIntervalMs?: number;
  retryBackoffMultiplier?: number;
  retryMaxIntervalMs?: number;
  referencedByProcesses?: Array<{
    processDefinitionId: string;
    processName: string;
    versionNumber: number;
  }>;
  permittedServices?: Array<{
    serviceId: string;
    serviceName: string;
    connectionStatus?: string;
  }>;
}

// Config history entry (US-025 lịch sử thay đổi retry/timeout)
export interface TopicConfigHistoryEntry {
  id: string;
  changedAt: string;
  changedByName: string;
  beforeConfig: UpdateTopicConfigRequest;
  afterConfig: UpdateTopicConfigRequest;
  reason?: string;
}

export const TopicListActions = createActionGroup({
  source: 'TopicList',
  events: {
    // Load list (US-025)
    'Load List': props<{ filter: TopicListFilter }>(),
    'Load List Success': props<{ items: Array<TopicResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    // Filter / pagination / search
    'Set Filter': props<{ filter: Partial<TopicListFilter> }>(),
    'Clear Filter': emptyProps(),
    'Set Page': props<{ page: number }>(),
    'Set Page Size': props<{ pageSize: number }>(),
    'Set Search': props<{ search: string }>(),

    // Update config retry/timeout (US-025)
    'Update Config': props<{ id: string; config: UpdateTopicConfigRequest }>(),
    'Update Config Success': props<{ id: string; response: TopicResponse }>(),
    'Update Config Failure': props<{ id: string; error: ApplicationError }>(),

    // Topic detail (API chưa tồn tại)
    'Load Topic Detail': props<{ id: string }>(),
    'Load Topic Detail Success': props<{ response: TopicDetailResponse }>(),
    'Load Topic Detail Failure': props<{ error: ApplicationError }>(),
    'Clear Topic Detail': emptyProps(),

    // Config history (API chưa tồn tại)
    'Load Config History': props<{ id: string }>(),
    'Load Config History Success': props<{ id: string; entries: TopicConfigHistoryEntry[] }>(),
    'Load Config History Failure': props<{ error: ApplicationError }>(),
    'Clear Config History': emptyProps(),

    // Refresh, reset, clear errors
    'Refresh': emptyProps(),
    'Clear Row Action Error': props<{ id: string }>(),
    'Clear Detail Error': emptyProps(),
    'Clear Load Error': emptyProps(),
    'Reset': emptyProps(),
  },
});
