import { ReportJob } from './job.model';

export type DLQStatus = 'PENDING_REVIEW' | 'RETRIED' | 'DISCARDED';

export interface DeadLetterRecord {
  id: string;
  jobId: string;
  job?: ReportJob;
  failedStep: 'PULL' | 'PUSH' | 'WEBHOOK' | 'STORAGE_UPLOAD';
  attemptCount: number;
  status: DLQStatus;
  discardReason?: string;
  resolvedByAdminId?: string;
  createdAt: string;
  resolvedAt?: string;
}
