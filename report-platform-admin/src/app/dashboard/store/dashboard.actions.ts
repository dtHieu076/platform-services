import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DashboardStats } from '../../shared/types/dashboard.model';
import { ReportJob } from '../../shared/types/job.model';

export const DashboardActions = createActionGroup({
  source: 'Dashboard',
  events: {
    'Load Stats': emptyProps(),
    'Load Stats Success': props<{ stats: DashboardStats; recentJobs: ReportJob[] }>(),
    'Load Stats Failure': props<{ error: string }>()
  }
});
