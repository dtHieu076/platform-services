import { ProcessInstanceListItemResponse, Pagination } from '../../../../core/api';

export interface ProcessInstanceListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: ProcessInstanceListItemResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialProcessInstanceListState: ProcessInstanceListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
};
