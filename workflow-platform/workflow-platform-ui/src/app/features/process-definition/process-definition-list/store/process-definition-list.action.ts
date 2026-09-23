import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { ProcessDefinitionListItemResponse } from '../../models';
import {
    ProcessDefinitionListQuery,
    ProcessDefinitionSortDirection,
    ProcessDefinitionSortField,
} from '../types/process-definition-list.interface';

export const ProcessDefinitionListActions = createActionGroup({
    source: 'Process Definition List',
  events: {
      'Load List': props<{
          filter: ProcessDefinitionListQuery;
      }>(),

      'Load List Success': props<{
          items: ProcessDefinitionListItemResponse[];
          pagination: Pagination | null;
      }>(),

      'Load List Failure': props<{
          error: ApplicationError;
      }>(),

      'Set Filter': props<{
          filter: Partial<ProcessDefinitionListQuery>;
      }>(),

    'Clear Filter': emptyProps(),

      'Set Page': props<{
          page: number;
      }>(),

      'Set Page Size': props<{
          pageSize: number;
      }>(),

      'Set Search': props<{
          search?: string;
      }>(),

      'Set Sort': props<{
          sortBy: ProcessDefinitionSortField;
          sortDir: ProcessDefinitionSortDirection;
      }>(),

    'Refresh': emptyProps(),

    'Reset': emptyProps(),
  },
});