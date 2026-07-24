import { IncidentDetailResponse } from '../../../../core/api';

export interface IncidentDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: IncidentDetailResponse | null;
  error: any | null;
  lastLoadId: string | null;

  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;

  commentStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  commentError: any | null;

  confirmingAction: 'retry' | 'resolve' | null;
}

export const initialIncidentDetailState: IncidentDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  lastLoadId: null,
  actionStatus: 'idle',
  actionError: null,
  commentStatus: 'idle',
  commentError: null,
  confirmingAction: null,
};