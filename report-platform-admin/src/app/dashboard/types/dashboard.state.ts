import { DashboardStats } from '../../shared/types/dashboard.model';
import { ReportJob } from '../../shared/types/job.model';
import { LoadingState } from '../../shared/types/common.model';

export interface DashboardState {
  stats: DashboardStats | null;
  recentJobs: ReportJob[];
  status: LoadingState;
  error: string | null;
}

export const initialDashboardState: DashboardState = {
  stats: null,
  recentJobs: [],
  status: 'idle',
  error: null
};
