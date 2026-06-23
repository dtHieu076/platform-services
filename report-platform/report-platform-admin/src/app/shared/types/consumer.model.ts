export type ConsumerStatus = 'ACTIVE' | 'REVOKED';

export interface ConsumerRegistration {
  id: string;
  tenantId: string;
  tenantCode?: string;
  apiKeyPrefix: string;
  apiKey?: string;
  requestRateLimitPerMin: number;
  maxConcurrentJobs: number;
  maxJobsPerDay: number;
  status: ConsumerStatus;
  createdAt: string;
  updatedAt: string;
}
