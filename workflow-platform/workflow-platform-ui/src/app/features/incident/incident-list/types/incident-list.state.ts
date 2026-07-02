import { IncidentListItemResponse, Pagination } from '../../../../core/api';

export interface IncidentListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: IncidentListItemResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialIncidentListState: IncidentListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
};
