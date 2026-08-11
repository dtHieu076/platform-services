export type ConsumerStatus = 'ACTIVE' | 'REVOKED';

export interface ConsumerRegistration {
  id: string;
  tenantId: string;
  tenantCode?: string;

  consumerCode?: string;
  name?: string;
  description?: string;
  webhookUrl?: string;

  apiKeyPrefix: string;
  apiKey?: string;

  requestRateLimitPerMin?: number;
  maxConcurrentJobs?: number;
  maxJobsPerDay?: number;

  status: ConsumerStatus;
  createdAt: string;
  updatedAt: string;
}