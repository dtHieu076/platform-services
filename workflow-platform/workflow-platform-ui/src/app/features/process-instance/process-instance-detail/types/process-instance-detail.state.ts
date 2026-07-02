import { ProcessInstanceDetailResponse } from '../../../../core/api';

export interface ProcessInstanceDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ProcessInstanceDetailResponse | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialProcessInstanceDetailState: ProcessInstanceDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
