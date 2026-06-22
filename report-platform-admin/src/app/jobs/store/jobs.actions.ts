import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ReportJob } from '../../shared/types/job.model';

export const JobsActions = createActionGroup({
  source: 'Jobs',
  events: {
    'Load Jobs': emptyProps(),
    'Load Jobs Success': props<{ jobs: ReportJob[] }>(),
    'Load Jobs Failure': props<{ error: string }>(),
    'Force Cancel Job': props<{ jobId: string; reason: string }>(),
    'Force Cancel Job Success': props<{ jobId: string }>(),
    'Force Cancel Job Failure': props<{ error: string }>()
  }
});
