import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { IncidentDetailResponse } from '../../../../core/api';

export const IncidentDetailActions = createActionGroup({
  source: 'IncidentDetail',
  events: {
    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ response: IncidentDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Retry': props<{ id: string; note?: string }>(),
    'Retry Success': props<{ response: any }>(),
    'Retry Failure': props<{ error: any }>(),
    'Resolve': props<{ id: string; resolutionNote: string }>(),
    'Resolve Success': props<{ response: IncidentDetailResponse }>(),
    'Resolve Failure': props<{ error: any }>(),
    'Bulk Retry': props<{ filter: any; note?: string }>(),
    'Bulk Retry Success': props<{ response: any }>(),
    'Bulk Retry Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
