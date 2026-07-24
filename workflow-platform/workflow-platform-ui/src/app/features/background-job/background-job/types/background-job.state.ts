import { BackgroundJobResponse } from '../../../../core/api';

export interface BackgroundJobState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  job: BackgroundJobResponse | null;
  error: any | null;
}

export const initialBackgroundJobState: BackgroundJobState = {
  status: 'idle',
  job: null,
  error: null,
};
