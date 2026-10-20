import { inject, Injectable } from '@angular/core';

import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { ServiceListQuery } from '../service-list/types/service-list.interface';

import {
  CredentialResponse,
  HealthCheckResponse,
  IssueCredentialRequest,
  RegisterServiceRequest,
  ServiceAvailabilityResponse,
  ServiceDetailResponse,
  ServiceListItemResponse,
  ServiceLookupResponse,
  ServiceResponse,
  UpdateProcessPermissionsRequest,
  UpdateServiceRequest,
  GrantServiceTopicPermissionRequest,
  ServiceTopicPermissionResponse,
  GroupedTopicPermissionsFilter,
  GroupedTopicPermissionsResponse,
  BulkGrantTopicPermissionsRequest,
  BulkGrantTopicPermissionsResponse,
  RecentFailureItemResponse,
  ServiceMetricsResponse,
  ServiceProcessPermissionResponse,
  ServiceLiveStatsResponse,
  MetricsGranularityInput,
  ServiceMetricsRangeResponse,
} from '../models';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class IntegrationService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/services';

  private options(environment?: string, params?: Record<string, string | number | boolean | undefined>) {
    return { environment: environment || this.env.current(), params };
  }

  integrationActivateService(environment: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ServiceResponse>>(
      `${this.root}/${encodeURIComponent(id)}/activate`,
      {},
      this.options(environment),
    );
  }

  integrationGetById(environment: string, id: string, statsFrom?: string, statsTo?: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ServiceDetailResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.options(environment, { statsFrom, statsTo }),
    );
  }

  integrationHealthCheck(environment: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<HealthCheckResponse>>(
      `${this.root}/${encodeURIComponent(id)}/health-check`,
      {},
      this.options(environment),
    );
  }

  integrationIssueCredential(environment: string, id: string, body: IssueCredentialRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<CredentialResponse>, IssueCredentialRequest>(
      `${this.root}/${encodeURIComponent(id)}/credentials`,
      body,
      this.options(environment),
    );
  }

  integrationList(environment: string, query: ServiceListQuery) {
    return this.http.getJson<PageResponse<ServiceListItemResponse>>(
      this.root,
      this.options(environment, {
        page: query.page,
        pageSize: query.pageSize,
        search: query.search,
        status: query.status,
        ownerTeamId: query.ownerTeamId,
        connectionStatus: query.connectionStatus,
      }),
    );
  }

  integrationLookupServices(environment: string, search?: string, limit: number = 100) {
    const normalizedSearch = search?.trim() || undefined;

    return this.http.getJson<ApiResponse<ServiceLookupResponse[]>>(
      `${this.root}/lookup`,
      this.options(environment, { search: normalizedSearch, limit }),
    );
  }

  integrationRegister(environment: string, body: RegisterServiceRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ServiceResponse>, RegisterServiceRequest>(
      this.root,
      body,
      this.options(environment),
    );
  }

  integrationRevokeCredential(environment: string, id: string, credentialId: string, ..._: unknown[]) {
    return this.http.deleteJson<ApiResponse<object>>(
      `${this.root}/${encodeURIComponent(id)}/credentials/${encodeURIComponent(credentialId)}`,
      this.options(environment),
    );
  }

  integrationGetGroupedTopicPermissions(
    environment: string,
    serviceId: string,
    filter: GroupedTopicPermissionsFilter = {},
  ) {
    return this.http.getJson<ApiResponse<GroupedTopicPermissionsResponse>>(
      `${this.root}/${encodeURIComponent(serviceId)}/permissions/topics/grouped`,
      this.options(environment, {
        search: filter.search,
      }),
    );
  }

  integrationBulkGrantTopicPermissions(environment: string, serviceId: string, topicIds: readonly string[]) {
    const body: BulkGrantTopicPermissionsRequest = {
      topicIds: [...topicIds],
    };
    return this.http.postJson<ApiResponse<BulkGrantTopicPermissionsResponse>, BulkGrantTopicPermissionsRequest>(
      `${this.root}/${encodeURIComponent(serviceId)}/permissions/topics/bulk`,
      body,
      this.options(environment),
    );
  }

  integrationSuspendService(environment: string, id: string, body: Record<string, string>, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ServiceResponse>, Record<string, string>>(
      `${this.root}/${encodeURIComponent(id)}/suspend`,
      body,
      this.options(environment),
    );
  }

  integrationUnregisterService(environment: string, id: string, ..._: unknown[]) {
    return this.http.deleteJson<ApiResponse<object>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.options(environment),
    );
  }

  integrationUpdate(environment: string, id: string, body: UpdateServiceRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<ServiceResponse>, UpdateServiceRequest>(
      `${this.root}/${encodeURIComponent(id)}`,
      body,
      this.options(environment),
    );
  }

  integrationUpdateProcessPermissions(
    environment: string,
    id: string,
    body: UpdateProcessPermissionsRequest,
  ): Observable<ApiResponse<ServiceProcessPermissionResponse[]>> {
    return this.http.putJson<ApiResponse<ServiceProcessPermissionResponse[]>, UpdateProcessPermissionsRequest>(
      `${this.root}/${encodeURIComponent(id)}/permissions/processes`,
      body,
      this.options(environment),
    );
  }

  integrationGrantTopicPermission(environment: string, id: string, topicId: string) {
    const body: GrantServiceTopicPermissionRequest = { topicId };
    return this.http.postJson<ApiResponse<ServiceTopicPermissionResponse>, GrantServiceTopicPermissionRequest>(
      `${this.root}/${encodeURIComponent(id)}/permissions/topics`,
      body,
      this.options(environment),
    );
  }
  integrationRevokeTopicPermission(environment: string, id: string, permissionId: string) {
    return this.http.deleteJson<void>(
      `${this.root}/${encodeURIComponent(id)}/permissions/topics/${encodeURIComponent(permissionId)}`,
      this.options(environment),
    );
  }
  integrationCheckAvailability(environment: string, serviceId: string) {
    return this.http.getJson<ApiResponse<ServiceAvailabilityResponse>>(
      `${this.root}/availability`,
      this.options(environment, {
        serviceId,
      }),
    );
  }
  integrationGetRecentFailures(environment: string, id: string, hours: number = 24, limit: number = 20) {
    return this.http.getJson<ApiResponse<RecentFailureItemResponse[]>>(
      `${this.root}/${encodeURIComponent(id)}/recent-failures`,
      this.options(environment, { hours, limit }),
    );
  }

  integrationGetServiceMetrics(environment: string, id: string, days: number = 7) {
    return this.http.getJson<ApiResponse<ServiceMetricsResponse[]>>(
      `${this.root}/${encodeURIComponent(id)}/metrics`,
      this.options(environment, { days }),
    );
  }

  integrationListProcessPermissions(environment: string, id: string) {
    return this.http.getJson<ApiResponse<ServiceProcessPermissionResponse[]>>(
      `${this.root}/${encodeURIComponent(id)}/permissions/processes`,
      this.options(environment),
    );
  }
  integrationGetLiveStats(environment: string, id: string) {
    return this.http.getJson<ApiResponse<ServiceLiveStatsResponse>>(
      `${this.root}/${encodeURIComponent(id)}/live-stats`,
      this.options(environment),
    );
  }
  integrationGetServiceMetricsRange(
    environment: string,
    id: string,
    params: {
      from: string;
      to: string;
      granularity?: MetricsGranularityInput;
      comparePrevious?: boolean;
    },
  ) {
    return this.http.getJson<ApiResponse<ServiceMetricsRangeResponse>>(
      `${this.root}/${encodeURIComponent(id)}/metrics/range`,
      this.options(environment, {
        from: params.from,
        to: params.to,
        granularity: params.granularity && params.granularity !== 'auto' ? params.granularity : undefined,
        comparePrevious: typeof params.comparePrevious === 'boolean' ? params.comparePrevious : undefined,
      }),
    );
  }
}
