import { ReportJob } from '../../shared/types/job.model';
import { LoadingState } from '../../shared/types/common.model';

export interface JobsState {
  jobs: ReportJob[];
  status: LoadingState;
  error: string | null;
}

export const initialJobsState: JobsState = {
  jobs: [],
  status: 'idle',
  error: null
};
