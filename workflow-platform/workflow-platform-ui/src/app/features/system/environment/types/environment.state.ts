import { EnvironmentResponse } from '../../../../core/api';

export interface EnvironmentState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  environments: EnvironmentResponse[] | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialEnvironmentState: EnvironmentState = {
  status: 'idle',
  environments: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
