// Path: report-platform-admin/src/app/shared/mocks/mock-db.ts
// Central stateful mock database representing state in memory for the Admin Console.

export interface Tenant {
  id: string;
  tenantCode: string;
  name: string;
  description?: string;
  status: 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';
  requestRateLimitPerMin?: number; // Tích hợp Đề xuất 1
  maxConcurrentJobs?: number;      // Tích hợp Đề xuất 1
  maxJobsPerDay?: number;          // Tích hợp Đề xuất 1
  createdAt: string;
  updatedAt: string;
  s3Bucket?: string;
}

export interface ProviderRegistration {
  id: string;
  tenantId: string;
  tenantCode?: string;
  callbackUrl: string;
  apiKeyPrefix: string;
  apiKey?: string;
  status: 'ACTIVE' | 'REVOKED';
  createdAt: string;
  updatedAt: string;
}

export interface ConsumerRegistration {
  id: string;
  tenantId: string;
  tenantCode?: string;
  apiKeyPrefix: string;
  apiKey?: string;
  requestRateLimitPerMin: number;
  maxConcurrentJobs: number;
  maxJobsPerDay: number;
  status: 'ACTIVE' | 'REVOKED';
  createdAt: string;
  updatedAt: string;
}

export interface ReportTemplate {
  id: string;
  tenantId: string;
  tenantCode?: string;
  fileStorageKey: string;
  jrxmlChecksum: string;
  outputFormatsSupported: string[];
  createdAt: string;
}

export interface ReportDefinition {
  id: string;
  tenantId: string;
  tenantCode?: string;
  reportCode: string;
  status: 'ACTIVE' | 'INACTIVE';
  currentActiveVersionId?: string;
  currentActiveVersion?: {
    id: string;
    reportDefinitionId: string;
    versionNumber: string;
    schemaJson: any[];
    templateId: string;
    templateComplexity: 'LOW' | 'MEDIUM' | 'HIGH';
    subReportCount: number;
    defaultOutputFormat: string;
    status: 'DRAFT' | 'ACTIVE' | 'DEPRECATED';
    createdAt: string;
  };
  createdAt: string;
  updatedAt: string;
}

export interface ReportJob {
  id: string;
  tenantId: string;
  tenantCode?: string;
  reportDefinitionVersionId: string;
  reportCode?: string;
  versionNumber?: string;
  channelRequested: 'AUTO' | 'SYNC' | 'ASYNC';
  channelResolved?: 'SYNC' | 'ASYNC';
  params: any;
  status: 'PENDING' | 'RESOLVING_DATA' | 'PROCESSING' | 'RENDERING' | 'AWAITING_RETRY' | 'DEAD_LETTER' | 'SUCCESS' | 'FAILED' | 'CANCELLED';
  createdAt: string;
  completedAt?: string;
  updatedAt: string;
}

export interface DeadLetterRecord {
  id: string;
  jobId: string;
  failedStep: 'PULL' | 'PUSH' | 'WEBHOOK' | 'STORAGE_UPLOAD';
  attemptCount: number;
  status: 'PENDING_REVIEW' | 'RETRIED' | 'DISCARDED';
  createdAt: string;
}

export interface SharePermission {
  id: string;
  ownerTenantId: string;
  ownerTenantCode?: string;
  targetTenantId: string;
  targetTenantCode?: string;
  reportCode: string;
  expiresAt?: string;
  createdAt: string;
}

export interface AuditLog {
  id: string;
  tenantId?: string;
  tenantCode?: string;
  actorType: 'ADMIN' | 'CONSUMER' | 'PROVIDER' | 'SYSTEM';
  actorId?: string;
  action: string;
  targetEntityType?: string;
  targetEntityId?: string;
  result: 'SUCCESS' | 'FAIL';
  createdAt: string;
}

export class MockDatabase {
  // Path: report-platform-admin/src/app/shared/mocks/mock-db.ts

  public static tenants: Tenant[] = [
    {
      id: 't1',
      tenantCode: 'sales-service',
      name: 'Sales Service',
      description: 'Internal Sales',
      requestRateLimitPerMin: 120,
      maxConcurrentJobs: 20,
      maxJobsPerDay: 5000,
      s3Bucket: 'report-platform-sales-bucket', // Mock bucket độc lập
      status: 'ACTIVE',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    },
    {
      id: 't2',
      tenantCode: 'hr-service',
      name: 'HR Service',
      description: 'Internal HR Payroll',
      requestRateLimitPerMin: 60,
      maxConcurrentJobs: 10,
      maxJobsPerDay: 2000,
      s3Bucket: 'report-platform-hr-bucket', // Mock bucket độc lập
      status: 'ACTIVE',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    },
    {
      id: 't3',
      tenantCode: 'crm-service',
      name: 'CRM Service',
      requestRateLimitPerMin: 100,
      maxConcurrentJobs: 15,
      maxJobsPerDay: 3000,
      status: 'SUSPENDED',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    }
  ];

  public static providers: ProviderRegistration[] = [
    { id: 'p-1', tenantId: 't1', tenantCode: 'sales-service', callbackUrl: 'https://sales.api.internal/report-data', apiKeyPrefix: 'rk_ab12', status: 'ACTIVE', createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() }
  ];

  public static consumers: ConsumerRegistration[] = [
    { id: 'c-1', tenantId: 't2', tenantCode: 'bi-dashboard', apiKeyPrefix: 'rk_cd56', requestRateLimitPerMin: 120, maxConcurrentJobs: 5, maxJobsPerDay: 5000, status: 'ACTIVE', createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() }
  ];

  public static templates: ReportTemplate[] = [
    { id: 'temp-1', tenantId: 't1', tenantCode: 'sales-service', fileStorageKey: 'templates/tenant-sales/monthly-invoice.jrxml', jrxmlChecksum: 'sha256:8f4a21e0...', outputFormatsSupported: ['PDF', 'XLSX'], createdAt: new Date().toISOString() }
  ];

  public static definitions: ReportDefinition[] = [
    {
      id: 'def-1',
      tenantId: 't1',
      tenantCode: 'sales-service',
      reportCode: 'MONTHLY_SALES',
      status: 'ACTIVE',
      currentActiveVersionId: 'v-1',
      currentActiveVersion: {
        id: 'v-1',
        reportDefinitionId: 'def-1',
        versionNumber: '1.0',
        schemaJson: [{ name: 'month', type: 'string', required: true, description: 'ISO format YYYY-MM' }],
        templateId: 'temp-1',
        templateComplexity: 'MEDIUM',
        subReportCount: 0,
        defaultOutputFormat: 'PDF',
        status: 'ACTIVE',
        createdAt: new Date().toISOString()
      },
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    }
  ];

  public static jobs: ReportJob[] = [
    { id: 'job-101', tenantId: 't1', tenantCode: 'sales-service', reportDefinitionVersionId: 'v-1.0', reportCode: 'MONTHLY_SALES', versionNumber: '1.0', channelRequested: 'AUTO', channelResolved: 'SYNC', params: { month: '2026-06' }, status: 'SUCCESS', createdAt: new Date().toISOString(), completedAt: new Date().toISOString(), updatedAt: new Date().toISOString() },
    { id: 'job-102', tenantId: 't2', tenantCode: 'hr-service', reportDefinitionVersionId: 'v-2.0', reportCode: 'EMPLOYEE_LEAVE', versionNumber: '2.0', channelRequested: 'ASYNC', channelResolved: 'ASYNC', params: { year: 2026 }, status: 'PROCESSING', createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() },
    { id: 'job-103', tenantId: 't1', tenantCode: 'sales-service', reportDefinitionVersionId: 'v-1.0', reportCode: 'MONTHLY_SALES', versionNumber: '1.0', channelRequested: 'ASYNC', channelResolved: 'ASYNC', params: { month: '2026-05' }, status: 'DEAD_LETTER', createdAt: new Date().toISOString(), updatedAt: new Date().toISOString() }
  ];

  public static deadLetters: DeadLetterRecord[] = [
    { id: 'dlq-1', jobId: 'job-103', failedStep: 'PULL', attemptCount: 3, status: 'PENDING_REVIEW', createdAt: new Date().toISOString() }
  ];

  public static sharePermissions: SharePermission[] = [
    { id: 'sp-1', ownerTenantId: 't1', ownerTenantCode: 'sales-service', targetTenantId: 't2', targetTenantCode: 'bi-dashboard', reportCode: 'MONTHLY_SALES', expiresAt: undefined, createdAt: new Date().toISOString() }
  ];

  public static auditLogs: AuditLog[] = [
    { id: 'aud-001', actorType: 'ADMIN', actorId: 'admin01', action: 'DLQ_DISCARDED', targetEntityType: 'dead_letter_record', targetEntityId: 'dlq-1', result: 'SUCCESS', createdAt: new Date().toISOString() },
    { id: 'aud-002', actorType: 'SYSTEM', action: 'PROVIDER_KEY_REGENERATED', targetEntityType: 'provider_registration', targetEntityId: 'p-1', result: 'SUCCESS', createdAt: new Date().toISOString() }
  ];

  public static getDashboardSummary() {
    return {
      stats: {
        totalJobsToday: this.jobs.filter(j => j.status === 'SUCCESS').length + 13,
        successRateToday: 0.962,
        pendingDLQ: this.deadLetters.filter(d => d.status === 'PENDING_REVIEW').length,
        activeTenantsCount: this.tenants.filter(t => t.status === 'ACTIVE').length,
        byStatus: [
          { status: 'SUCCESS', count: this.jobs.filter(j => j.status === 'SUCCESS').length },
          { status: 'FAILED', count: this.jobs.filter(j => j.status === 'FAILED').length },
          { status: 'PENDING', count: this.jobs.filter(j => j.status === 'PENDING').length },
          { status: 'PROCESSING', count: this.jobs.filter(j => j.status === 'PROCESSING').length },
          { status: 'DEAD_LETTER', count: this.jobs.filter(j => j.status === 'DEAD_LETTER').length }
        ],
        avgRenderTimeMs: 1250
      },
      recentJobs: this.jobs.slice(0, 5)
    };
  }
}