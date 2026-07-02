import { ProcessDefinitionListItemResponse, Pagination } from '../../../../core/api';

export interface ProcessDefinitionListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: ProcessDefinitionListItemResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialProcessDefinitionListState: ProcessDefinitionListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
};
