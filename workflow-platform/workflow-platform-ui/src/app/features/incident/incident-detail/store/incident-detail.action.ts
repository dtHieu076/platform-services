import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { IncidentDetailResponse } from '../../../../core/api';

export interface IncidentComment {
  id: string;
  content: string;
  authorName: string;
  createdAt: string;
}

export const IncidentDetailActions = createActionGroup({
  source: 'IncidentDetail',
  events: {
    // Load (US-021)
    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ response: IncidentDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Refresh Detail': emptyProps(),

    // Retry (US-022) — 2 nhánh xử lý ở BE (job-linked vs non-job)
    'Retry': props<{ id: string; note?: string }>(),
    'Retry Success': props<{ response: any }>(),
    'Retry Failure': props<{ error: any }>(),

    // Resolve manual (US-024)
    'Resolve': props<{ id: string; resolutionNote: string }>(),
    'Resolve Success': props<{ response: IncidentDetailResponse }>(),
    'Resolve Failure': props<{ error: any }>(),

    // Comments (US-021) — API chưa tồn tại
    'Add Comment': props<{ id: string; content: string }>(),
    'Add Comment Success': props<{ response: IncidentDetailResponse }>(),
    'Add Comment Failure': props<{ error: any }>(),

    'Delete Comment': props<{ incidentId: string; commentId: string }>(),
    'Delete Comment Success': props<{ commentId: string }>(),
    'Delete Comment Failure': props<{ error: any }>(),

    // Confirm dialog state cho 2-step actions
    'Set Confirming Action': props<{ action: 'retry' | 'resolve' | null }>(),

    // Errors dismissal
    'Clear Action Error': emptyProps(),
    'Clear Load Error': emptyProps(),
    'Reset': emptyProps(),
  },
});