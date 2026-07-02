import { ProcessDefinitionDetailResponse } from '../../../../core/api';

export interface ProcessDefinitionDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ProcessDefinitionDetailResponse | null;
  error: any | null;
}

export const initialProcessDefinitionDetailState: ProcessDefinitionDetailState = {
  status: 'idle',
  detail: null,
  error: null,
};
