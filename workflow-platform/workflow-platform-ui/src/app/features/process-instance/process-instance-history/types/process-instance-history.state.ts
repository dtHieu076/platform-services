import { ProcessInstanceHistoryResponse } from '../../../../core/api';

export interface ProcessInstanceHistoryState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  history: ProcessInstanceHistoryResponse | null;
  error: any | null;
}

export const initialProcessInstanceHistoryState: ProcessInstanceHistoryState = {
  status: 'idle',
  history: null,
  error: null,
};
