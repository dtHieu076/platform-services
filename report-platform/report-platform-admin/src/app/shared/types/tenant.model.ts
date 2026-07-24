// Path: report-platform-admin/src/app/shared/types/tenant.model.ts

export type TenantStatus = 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';

export interface Tenant {
  id: string;
  tenantCode: string;
  name: string;
  description?: string;
  status: TenantStatus;

  requestRateLimitPerMin?: number;
  maxConcurrentJobs?: number;
  maxJobsPerDay?: number;
  s3Bucket?: string;

  createdAt: string;
  updatedAt: string;
}