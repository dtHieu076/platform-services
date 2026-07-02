import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ProcessInstanceListItemResponse,
  PageResponseProcessInstanceListItemResponse,
} from '../../../../core/api';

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

export const ProcessInstanceListActions = createActionGroup({
  source: 'ProcessInstanceList',
  events: {
    'Load List': props<{ filter: ProcessInstanceListFilter }>(),
    'Load List Success': props<{ response: PageResponseProcessInstanceListItemResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
