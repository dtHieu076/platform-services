import { IncidentDetailResponse } from '../../../../core/api';

export interface IncidentDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: IncidentDetailResponse | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialIncidentDetailState: IncidentDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
