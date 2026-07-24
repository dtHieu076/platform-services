// mock-api.interceptor.ts
// Intercepts administrative API requests in mock environment to simulate server-side mutations in memory.

import { HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { delay, of } from 'rxjs';
import { MockDatabase } from '../mocks/mock-db';

export const mockApiInterceptor: HttpInterceptorFn = (req, next) => {
  const url = req.url;
  const method = req.method;

  // Intercept Admin Auth Login
  if (url.includes('/api/v1/admin/auth/login') && method === 'POST') {
    const body = req.body as any;
    const responseData = {
      success: true,
      data: {
        accessToken: 'mock-jwt-admin-token-xyz',
        expiresIn: 3600,
        adminUser: {
          id: 'adm_01',
          username: body?.username || 'admin',
          role: body?.username === 'admin' ? 'SUPER_ADMIN' : 'OPERATOR',
          status: 'ACTIVE',
          createdAt: new Date().toISOString()
        }
      }
    };
    return of(new HttpResponse({ status: 200, body: responseData })).pipe(delay(400));
  }

  // Intercept Providers POST
  if (url.endsWith('/api/v1/admin/providers') && method === 'POST') {
    const body = req.body as any;
    const tenant = MockDatabase.tenants.find(t => t.id === body.tenantId);
    const newProvider = {
      id: 'p-' + Math.random().toString(36).substr(2, 9),
      tenantId: body.tenantId,
      tenantCode: tenant ? tenant.tenantCode : 'unknown',
      callbackUrl: body.callbackUrl,
      apiKeyPrefix: 'rk_' + Math.random().toString(36).substr(2, 4),
      status: 'ACTIVE' as const,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };
    MockDatabase.providers.push(newProvider);
    return of(new HttpResponse({ status: 201, body: { success: true, data: { ...newProvider, apiKey: 'raw_key_shown_once_xyz123' } } })).pipe(delay(300));
  }

  // Intercept Providers API Key Regeneration POST
  if (url.match(/\/api\/v1\/admin\/providers\/[^/]+\/regenerate-key/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const p = MockDatabase.providers.find(prov => prov.id === id);
    if (p) {
      p.apiKeyPrefix = 'rk_' + Math.random().toString(36).substr(2, 4);
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: { apiKey: 'raw_key_regenerated_999xxx', apiKeyPrefix: p ? p.apiKeyPrefix : 'rk_new' } } })).pipe(delay(300));
  }

  // Intercept Consumers POST
  if (url.endsWith('/api/v1/admin/consumers') && method === 'POST') {
    const body = req.body as any;
    const tenant = MockDatabase.tenants.find(t => t.id === body.tenantId);
    const newConsumer = {
      id: 'c-' + Math.random().toString(36).substr(2, 9),
      tenantId: body.tenantId,
      tenantCode: tenant ? tenant.tenantCode : 'unknown',
      apiKeyPrefix: 'rk_' + Math.random().toString(36).substr(2, 4),
      requestRateLimitPerMin: body.requestRateLimitPerMin,
      maxConcurrentJobs: body.maxConcurrentJobs,
      maxJobsPerDay: body.maxJobsPerDay,
      status: 'ACTIVE' as const,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };
    MockDatabase.consumers.push(newConsumer);
    return of(new HttpResponse({ status: 201, body: { success: true, data: { ...newConsumer, apiKey: 'raw_consumer_key_shown_once_abc456' } } })).pipe(delay(300));
  }

  // Intercept Consumers API Key Regeneration POST
  if (url.match(/\/api\/v1\/admin\/consumers\/[^/]+\/regenerate-key/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const c = MockDatabase.consumers.find(cons => cons.id === id);
    if (c) {
      c.apiKeyPrefix = 'rk_' + Math.random().toString(36).substr(2, 4);
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: { apiKey: 'raw_consumer_key_regenerated_777yyy', apiKeyPrefix: c ? c.apiKeyPrefix : 'rk_new' } } })).pipe(delay(300));
  }

  // Intercept Templates POST
  if (url.endsWith('/api/v1/admin/templates') && method === 'POST') {
    const newTemplate = {
      id: 'temp-' + Math.random().toString(36).substr(2, 9),
      tenantId: 't1',
      tenantCode: 'sales-service',
      fileStorageKey: 'templates/tenant-sales/' + Math.random().toString(36).substr(2, 5) + '.jrxml',
      jrxmlChecksum: 'sha256:mocked-checksum-' + Math.random().toString(36).substr(2, 8),
      outputFormatsSupported: ['PDF', 'XLSX'],
      createdAt: new Date().toISOString()
    };
    MockDatabase.templates.push(newTemplate);
    return of(new HttpResponse({ status: 201, body: { success: true, data: newTemplate } })).pipe(delay(400));
  }

  // Intercept Templates Test Render POST
  if (url.match(/\/api\/v1\/admin\/templates\/[^/]+\/test-render/) && method === 'POST') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: { previewUrl: 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf', expiresAt: new Date(Date.now() + 900000).toISOString() } } })).pipe(delay(300));
  }

  // Intercept Tenants GET (List)
  // Path: report-platform-admin/src/app/shared/interceptors/mock-api.interceptor.ts

  // Sửa lại khối Intercept Tenants POST (Create) trong file Interceptor:
  if (url.endsWith('/api/v1/admin/tenants') && method === 'POST') {
    const body = req.body as any;
    const newTenant = {
      id: 't-' + Math.random().toString(36).substr(2, 9),
      tenantCode: body.tenantCode,
      name: body.name,
      description: body.description,
      requestRateLimitPerMin: body.requestRateLimitPerMin || 120,
      maxConcurrentJobs: body.maxConcurrentJobs || 20,
      maxJobsPerDay: body.maxJobsPerDay || 5000,
      status: 'ACTIVE' as const,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };
    MockDatabase.tenants.push(newTenant);
    return of(new HttpResponse({ status: 201, body: { success: true, data: newTenant } })).pipe(delay(300));
  }

  // Intercept Tenants POST (Create)
  if (url.endsWith('/api/v1/admin/tenants') && method === 'POST') {
    const body = req.body as any;
    const newTenant = {
      id: 't-' + Math.random().toString(36).substr(2, 9),
      tenantCode: body.tenantCode,
      name: body.name,
      description: body.description,
      status: 'ACTIVE' as const,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };
    MockDatabase.tenants.push(newTenant);
    return of(new HttpResponse({ status: 201, body: { success: true, data: newTenant } })).pipe(delay(300));
  }

  // Intercept Tenant Status PATCH (Update status / Suspend)
  if (url.match(/\/api\/v1\/admin\/tenants\/[^/]+\/status/) && method === 'PATCH') {
    const body = req.body as any;
    const id = url.split('/').slice(-2)[0];
    const tenant = MockDatabase.tenants.find(t => t.id === id);
    if (tenant) {
      tenant.status = body.status;
      tenant.updatedAt = new Date().toISOString();
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: tenant } })).pipe(delay(300));
  }

  // Intercept Providers GET
  if (url.endsWith('/api/v1/admin/providers') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.providers } })).pipe(delay(300));
  }

  // Intercept Consumers GET
  if (url.endsWith('/api/v1/admin/consumers') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.consumers } })).pipe(delay(300));
  }

  // Intercept Templates GET
  if (url.endsWith('/api/v1/admin/templates') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.templates } })).pipe(delay(300));
  }

    // Intercept Report Definition Versions GET (List)
  if (url.match(/\/api\/v1\/admin\/report-definitions\/[^/]+\/versions/) && method === 'GET') {
    const mockVersions = [
      {
        id: 'v-1',
        versionNumber: '1.0',
        schemaJson: [],
        templateId: 'temp-1',
        templateComplexity: 'MEDIUM',
        subReportCount: 0,
        defaultOutputFormat: 'PDF',
        status: 'ACTIVE',
        publishedAt: new Date(Date.now() - 86400000).toISOString()
      },
      {
        id: 'v-2',
        versionNumber: '1.1',
        schemaJson: [],
        templateId: 'temp-1',
        templateComplexity: 'MEDIUM',
        subReportCount: 1,
        defaultOutputFormat: 'PDF',
        status: 'DRAFT',
        publishedAt: null
      }
    ];
    return of(new HttpResponse({ status: 200, body: { success: true, data: mockVersions } })).pipe(delay(200));
  }

  // Intercept Definitions GET
  if (url.endsWith('/api/v1/admin/report-definitions') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.definitions } })).pipe(delay(300));
  }

  // Intercept Report Definitions POST
  if (url.endsWith('/api/v1/admin/report-definitions') && method === 'POST') {
    const body = req.body as any;
    const tenant = MockDatabase.tenants.find(t => t.id === body.tenantId);
    const newDef = {
      id: 'def-' + Math.random().toString(36).substr(2, 9),
      tenantId: body.tenantId,
      tenantCode: tenant ? tenant.tenantCode : 'unknown',
      reportCode: body.reportCode,
      status: 'ACTIVE' as const,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };
    MockDatabase.definitions.push(newDef);
    return of(new HttpResponse({ status: 201, body: { success: true, data: newDef } })).pipe(delay(300));
  }

  // Intercept Report Definition Versions Publish POST
  if (url.match(/\/api\/v1\/admin\/report-definitions\/[^/]+\/versions\/[^/]+\/publish/) && method === 'POST') {
    const segments = url.split('/');
    const defId = segments[segments.length - 4];
    const def = MockDatabase.definitions.find(d => d.id === defId);
    if (def) {
      def.currentActiveVersionId = 'v-1';
      def.currentActiveVersion = {
        id: 'v-1',
        reportDefinitionId: def.id,
        versionNumber: '1.0',
        schemaJson: [],
        templateId: 'temp-1',
        templateComplexity: 'MEDIUM',
        subReportCount: 0,
        defaultOutputFormat: 'PDF',
        status: 'ACTIVE' as const,
        createdAt: new Date().toISOString()
      };
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: def } })).pipe(delay(300));
  }

  // Intercept Dead Letter Discard POST (Overriding previous blank implementation)
  if (url.match(/\/api\/v1\/admin\/dead-letters\/[^/]+\/discard/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const deadLetter = MockDatabase.deadLetters.find(d => d.id === id);
    if (deadLetter) {
      deadLetter.status = 'DISCARDED';
      const job = MockDatabase.jobs.find(j => j.id === deadLetter.jobId);
      if (job) {
        job.status = 'FAILED';
      }
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: { status: 'FAILED' } } })).pipe(delay(300));
  }

  // Intercept Share Permissions GET
  // Intercept Share Permissions POST
  if (url.endsWith('/api/v1/admin/share-permissions') && method === 'POST') {
    const body = req.body as any;
    const owner = MockDatabase.tenants.find(t => t.id === body.ownerTenantId);
    const target = MockDatabase.tenants.find(t => t.id === body.targetTenantId);
    const newPerm = {
      id: 'sp-' + Math.random().toString(36).substr(2, 9),
      ownerTenantId: body.ownerTenantId,
      ownerTenantCode: owner ? owner.tenantCode : 'unknown',
      targetTenantId: body.targetTenantId,
      targetTenantCode: target ? target.tenantCode : 'unknown',
      reportCode: body.reportCode,
      expiresAt: body.expiresAt,
      createdAt: new Date().toISOString()
    };
    MockDatabase.sharePermissions.push(newPerm);
    return of(new HttpResponse({ status: 201, body: { success: true, data: newPerm } })).pipe(delay(300));
  }

  if (url.endsWith('/api/v1/admin/share-permissions') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.sharePermissions } })).pipe(delay(300));
  }

  // Intercept Audit Logs GET
  if (url.endsWith('/api/v1/admin/audit-logs') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.auditLogs } })).pipe(delay(300));
  }

  // Intercept Dashboard summary GET
  if (url.endsWith('/api/v1/admin/dashboard-summary') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.getDashboardSummary() } })).pipe(delay(300));
  }

  // Intercept Jobs GET (List)
  if (url.endsWith('/api/v1/admin/jobs') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.jobs } })).pipe(delay(300));
  }

  // Intercept Job Force Cancel POST
  if (url.match(/\/api\/v1\/admin\/jobs\/[^/]+\/force-cancel/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const job = MockDatabase.jobs.find(j => j.id === id);
    if (job) {
      job.status = 'CANCELLED';
      job.updatedAt = new Date().toISOString();
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: job } })).pipe(delay(300));
  }

  // Intercept Dead Letters GET (List)
  if (url.endsWith('/api/v1/admin/dead-letters') && method === 'GET') {
    return of(new HttpResponse({ status: 200, body: { success: true, data: MockDatabase.deadLetters } })).pipe(delay(300));
  }

  // Intercept Dead Letter Retry POST
  if (url.match(/\/api\/v1\/admin\/dead-letters\/[^/]+\/retry/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const deadLetter = MockDatabase.deadLetters.find(d => d.id === id);
    if (deadLetter) {
      deadLetter.status = 'RETRIED';
      const job = MockDatabase.jobs.find(j => j.id === deadLetter.jobId);
      if (job) {
        job.status = 'PROCESSING';
      }
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: { status: 'AWAITING_RETRY' } } })).pipe(delay(300));
  }

  // Intercept Dead Letter Discard POST
  if (url.match(/\/api\/v1\/admin\/dead-letters\/[^/]+\/discard/) && method === 'POST') {
    const id = url.split('/').slice(-2)[0];
    const deadLetter = MockDatabase.deadLetters.find(d => d.id === id);
    if (deadLetter) {
      deadLetter.status = 'DISCARDED';
      const job = MockDatabase.jobs.find(j => j.id === deadLetter.jobId);
      if (job) {
        job.status = 'FAILED';
      }
    }
    return of(new HttpResponse({ status: 200, body: { success: true, data: { status: 'FAILED' } } })).pipe(delay(300));
  }

  // Fallback to real HTTP handler
  return next(req);
};



