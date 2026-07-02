import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ProcessDefinitionListItemResponse,
  PageResponseProcessDefinitionListItemResponse,
} from '../../../../core/api';

export interface ProcessDefinitionListFilter {
  page?: number;
  pageSize?: number;
  status?: string;
  teamId?: string;
  search?: string;
  tags?: string[];
  sortBy?: string;
  sortDir?: string;
}

export const ProcessDefinitionListActions = createActionGroup({
  source: 'ProcessDefinitionList',
  events: {
    'Load List': props<{ filter: ProcessDefinitionListFilter }>(),
    'Load List Success': props<{ response: PageResponseProcessDefinitionListItemResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
