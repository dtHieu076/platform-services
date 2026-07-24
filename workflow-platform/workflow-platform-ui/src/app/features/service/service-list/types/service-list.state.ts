import { ServiceResponse, Pagination } from '../../../../core/api';
import { ServiceListFilter } from '../store/service-list.action';

export interface ServiceListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: ServiceResponse[];
  pagination: Pagination | null;
  filter: ServiceListFilter;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialServiceListState: ServiceListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: { page: 1, pageSize: 20 },
  error: null,
  actionStatus: 'idle',
  actionError: null
};