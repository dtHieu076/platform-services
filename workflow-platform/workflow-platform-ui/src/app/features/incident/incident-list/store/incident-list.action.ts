import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  IncidentListItemResponse,
  PageResponseIncidentListItemResponse,
} from '../../../../core/api';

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
  sortDir?: string;
}

export const IncidentListActions = createActionGroup({
  source: 'IncidentList',
  events: {
    'Load List': props<{ filter: IncidentListFilter }>(),
    'Load List Success': props<{ response: PageResponseIncidentListItemResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
