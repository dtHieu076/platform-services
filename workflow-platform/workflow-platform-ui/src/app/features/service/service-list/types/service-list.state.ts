import { ServiceResponse, Pagination } from '../../../../core/api';

export interface ServiceListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: ServiceResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialServiceListState: ServiceListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
};
