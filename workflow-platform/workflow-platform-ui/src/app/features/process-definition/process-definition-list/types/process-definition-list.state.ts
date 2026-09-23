import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { OperationStatus } from '../../../../share/state/operation-status';
import { ProcessDefinitionListItemResponse } from '../../models';
import { ProcessDefinitionListQuery } from './process-definition-list.interface';

export interface ProcessDefinitionListState {
    status: OperationStatus;
  items: ProcessDefinitionListItemResponse[];
  pagination: Pagination | null;
    filter: ProcessDefinitionListQuery;
    error: ApplicationError | null;
}

export const initialProcessDefinitionListState:
    ProcessDefinitionListState = {
    status: 'idle',
    items: [],
    pagination: null,
    filter: {
        page: 1,
        pageSize: 20,
        sortBy: 'createdAt',
        sortDir: 'desc',
    },
    error: null,
};