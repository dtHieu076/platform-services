import { ServiceDetailResponse } from '../../../../core/api';

export interface ServiceDetailState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: ServiceDetailResponse | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
  credential: any | null;
  healthCheckResult: any | null;
}

export const initialServiceDetailState: ServiceDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
  credential: null,
  healthCheckResult: null,
};
