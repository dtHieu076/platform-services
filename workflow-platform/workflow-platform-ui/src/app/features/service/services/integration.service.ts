import { inject, Injectable } from '@angular/core';

import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';

import {
  CredentialResponse,
  HealthCheckResponse,
  IssueCredentialRequest,
  RegisterServiceRequest,
  ServiceDetailResponse,
  ServiceLookupResponse,
  ServiceResponse,
  UpdateProcessPermissionsRequest,
  UpdateServiceRequest,
  UpdateTopicPermissionsRequest
} from '../models';

@Injectable({ providedIn: 'root' })
export class IntegrationService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/services';

  private options(
    environment?: string,
    params?: Record<string, string | number | boolean | undefined>
  ) {
    return { environment: environment || this.env.current(), params };
  }

  integrationActivateService(environment: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ServiceResponse>>(
      `${this.root}/${encodeURIComponent(id)}/activate`,
      {},
      this.options(environment)
    );
  }

  integrationGetById(
    environment: string,
    id: string,
    statsFrom?: string,
    statsTo?: string,
    ..._: unknown[]
  ) {
    return this.http.getJson<ApiResponse<ServiceDetailResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.options(environment, { statsFrom, statsTo })
    );
  }

  integrationHealthCheck(environment: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<HealthCheckResponse>>(
      `${this.root}/${encodeURIComponent(id)}/health-check`,
      {},
      this.options(environment)
    );
  }

  integrationIssueCredential(
    environment: string,
    id: string,
    body: IssueCredentialRequest,
    ..._: unknown[]
  ) {
    return this.http.postJson<ApiResponse<CredentialResponse>, IssueCredentialRequest>(
      `${this.root}/${encodeURIComponent(id)}/credentials`,
      body,
      this.options(environment)
    );
  }

  integrationList(
    environment: string,
    page?: number,
    pageSize?: number,
    status?: string,
    ownerTeamId?: string,
    ..._: unknown[]
  ) {
    return this.http.getJson<PageResponse<ServiceResponse>>(
      this.root,
      this.options(environment, { page, pageSize, status, ownerTeamId })
    );
  }

  integrationLookupServices(environment: string, search?: string, limit: number = 100) {
    const normalizedSearch = search?.trim() || undefined;

    return this.http.getJson<ApiResponse<ServiceLookupResponse[]>>(
      `${this.root}/lookup`,
      this.options(environment, { search: normalizedSearch, limit })
    );
  }

  integrationRegister(environment: string, body: RegisterServiceRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ServiceResponse>, RegisterServiceRequest>(
      this.root,
      body,
      this.options(environment)
    );
  }

  integrationRevokeCredential(
    environment: string,
    id: string,
    credentialId: string,
    ..._: unknown[]
  ) {
    return this.http.deleteJson<ApiResponse<object>>(
      `${this.root}/${encodeURIComponent(id)}/credentials/${encodeURIComponent(credentialId)}`,
      this.options(environment)
    );
  }

  integrationSuspendService(
    environment: string,
    id: string,
    body: Record<string, string>,
    ..._: unknown[]
  ) {
    return this.http.postJson<ApiResponse<ServiceResponse>, Record<string, string>>(
      `${this.root}/${encodeURIComponent(id)}/suspend`,
      body,
      this.options(environment)
    );
  }

  integrationUnregisterService(environment: string, id: string, ..._: unknown[]) {
    return this.http.deleteJson<ApiResponse<object>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.options(environment)
    );
  }

  integrationUpdate(
    environment: string,
    id: string,
    body: UpdateServiceRequest,
    ..._: unknown[]
  ) {
    return this.http.putJson<ApiResponse<ServiceResponse>, UpdateServiceRequest>(
      `${this.root}/${encodeURIComponent(id)}`,
      body,
      this.options(environment)
    );
  }

  integrationUpdateProcessPermissions(
    environment: string,
    id: string,
    body: UpdateProcessPermissionsRequest,
    ..._: unknown[]
  ) {
    return this.http.putJson<ApiResponse<Record<string, unknown>>, UpdateProcessPermissionsRequest>(
      `${this.root}/${encodeURIComponent(id)}/process-permissions`,
      body,
      this.options(environment)
    );
  }

  integrationUpdateTopicPermissions(
    environment: string,
    id: string,
    body: UpdateTopicPermissionsRequest,
    ..._: unknown[]
  ) {
    return this.http.putJson<ApiResponse<Record<string, unknown>>, UpdateTopicPermissionsRequest>(
      `${this.root}/${encodeURIComponent(id)}/topic-permissions`,
      body,
      this.options(environment)
    );
  }
}