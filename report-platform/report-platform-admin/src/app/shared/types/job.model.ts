import { OutputFormat } from './template.model';

export type JobStatus =
  | 'PENDING'
  | 'RESOLVING_DATA'
  | 'PROCESSING'
  | 'RENDERING'
  | 'AWAITING_RETRY'
  | 'DEAD_LETTER'
  | 'SUCCESS'
  | 'FAILED'
  | 'CANCELLED';

export type ChannelRequested = 'AUTO' | 'SYNC' | 'ASYNC';
export type ChannelResolved = 'SYNC' | 'ASYNC';

export interface JobDeliveryPreference {
  webhookUrl?: string;
  useKafkaTopic: boolean;
  allowPolling: boolean;
}

export interface ReportResult {
  id: string;
  jobId: string;
  storageKey: string;
  outputFormat: OutputFormat;
  fileSizeBytes: number;
  checksum?: string;
  status: 'AVAILABLE' | 'EXPIRED';
  ttlExpiresAt: string;
  createdAt: string;
  downloadUrl?: string;
}

export interface DeadLetterSummary {
  failedStep: 'PULL' | 'PUSH' | 'WEBHOOK' | 'STORAGE_UPLOAD';
  attemptCount: number;
  lastErrorMessage?: string;
}

export interface ReportJob {
  id: string;
  tenantId: string;
  tenantCode?: string;
  reportDefinitionVersionId: string;
  reportCode?: string;
  versionNumber?: string;
  correlationId?: string;
  channelRequested: ChannelRequested;
  channelResolved?: ChannelResolved;
  autoDecisionReason?: string;
  params: Record<string, unknown>;
  deliveryPreference?: JobDeliveryPreference;
  status: JobStatus;
  failureReason?: string;
  result?: ReportResult;
  deadLetterInfo?: DeadLetterSummary;
  createdAt: string;
  startedAt?: string;
  completedAt?: string;
  updatedAt: string;
}

export interface JobStatusHistory {
  id: string;
  jobId: string;
  fromStatus?: JobStatus;
  toStatus: JobStatus;
  reason?: string;
  actorType: 'SYSTEM' | 'CONSUMER' | 'ADMIN';
  createdAt: string;
}

export interface RetryAttempt {
  id: string;
  jobId: string;
  attemptType: 'PULL' | 'PUSH' | 'WEBHOOK' | 'STORAGE_UPLOAD';
  attemptNumber: number;
  errorCode?: string;
  errorMessage?: string;
  attemptedAt: string;
  nextRetryAt?: string;
}
