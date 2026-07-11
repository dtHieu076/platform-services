import { ProcessDefinitionListItemResponse, Pagination } from '../../../../core/api';
import { ProcessDefinitionListFilter } from '../store/process-definition-list.action';

export interface ProcessDefinitionListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: ProcessDefinitionListItemResponse[];
  pagination: Pagination | null;
  filter: ProcessDefinitionListFilter;
  error: any | null;
}

export const initialProcessDefinitionListState: ProcessDefinitionListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: { page: 1, pageSize: 20, sortBy: 'createdAt', sortDir: 'desc' },
  error: null,
};