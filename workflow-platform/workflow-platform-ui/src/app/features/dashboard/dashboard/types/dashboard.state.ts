import { DashboardOverviewResponse } from '../../../../core/api';

export interface DashboardState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  overview: DashboardOverviewResponse | null;
  error: any | null;
}

export const initialDashboardState: DashboardState = {
  status: 'idle',
  overview: null,
  error: null,
};
