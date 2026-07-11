import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { PageResponseProcessDefinitionListItemResponse } from '../../../../core/api';

export interface ProcessDefinitionListFilter {
  page?: number;
  pageSize?: number;
  status?: string;
  teamId?: string;
  search?: string;
  tags?: string[];
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

export const ProcessDefinitionListActions = createActionGroup({
  source: 'ProcessDefinitionList',
  events: {
    // --- Load Danh sách (US-002) ---
    'Load List': props<{ filter: ProcessDefinitionListFilter }>(),
    'Load List Success': props<{ response: PageResponseProcessDefinitionListItemResponse }>(),
    'Load List Failure': props<{ error: any }>(),

    // --- Bộ lọc và phân trang ---
    'Set Filter': props<{ filter: Partial<ProcessDefinitionListFilter> }>(),
    'Clear Filter': emptyProps(),
    'Set Page': props<{ page: number }>(),
    'Set Page Size': props<{ pageSize: number }>(),
    'Set Search': props<{ search: string }>(),
    'Set Sort': props<{ sortBy: string; sortDir: 'asc' | 'desc' }>(),

    // --- Refresh & Reset ---
    'Refresh': emptyProps(),
    'Reset': emptyProps(),
  },
});