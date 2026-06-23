import { JobStatus } from './job.model';

export interface JobStatusSummary {
  status: JobStatus;
  count: number;
}

export interface DashboardStats {
  totalJobsToday: number;
  successRateToday: number;
  pendingDLQ: number;
  activeTenantsCount: number;
  byStatus: JobStatusSummary[];
  avgRenderTimeMs?: number;
}
