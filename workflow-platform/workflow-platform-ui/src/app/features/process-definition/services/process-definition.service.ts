import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { BackgroundJobResponse } from '../../background-job/public-api';
import {
  ArchiveProcessDefinitionRequest,
  ChangeOwnerRequest,
  DeployProcessDefinitionRequest,
  MigratePreflightRequest,
  MigrateProcessDefinitionRequest,
  SuspendProcessDefinitionRequest,
  UnarchiveProcessDefinitionRequest,
  UpdateMetadataRequest,
  ProcessDefinitionLookupResponse,
  ReferencedTopicResponse,
  MigratePreflightResponse,
  ProcessDefinitionDetailResponse,
  ProcessDefinitionExistsResponse,
  ProcessDefinitionResponse,
  ProcessDefinitionVersionResponse,
  ValidateBpmnResponse,
  VersionDiffResponse,
  ProcessDefinitionListItemResponse,
  TagsMasterResponse,
  ValidateBpmnRequest,
  BpmnReview,
  BpmnFinding,
  ReviewFindingRequest,
  PreviewPatchResponse,
  FullPatchResponse,
} from '../models';
import { ProcessDefinitionListQuery } from '../process-definition-list/types/process-definition-list.interface';

@Injectable({ providedIn: 'root' })
export class ProcessDefinitionService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/process-definitions';

  private opts(environment: string, params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment, params };
  }

  processDefinitionActivate(env: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessDefinitionResponse>>(
      `${this.root}/${encodeURIComponent(id)}/activate`,
      {},
      this.opts(env),
    );
  }

  processDefinitionArchive(env: string, id: string, body: ArchiveProcessDefinitionRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessDefinitionResponse>, ArchiveProcessDefinitionRequest>(
      `${this.root}/${encodeURIComponent(id)}/archive`,
      body,
      this.opts(env),
    );
  }

  processDefinitionChangeOwner(env: string, id: string, body: ChangeOwnerRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<ProcessDefinitionResponse>, ChangeOwnerRequest>(
      `${this.root}/${encodeURIComponent(id)}/owner`,
      body,
      this.opts(env),
    );
  }

  processDefinitionCheckProcessKeyExists(env: string, processKey: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ProcessDefinitionExistsResponse>>(
      '/api/v1/exists',
      this.opts(env, { processKey }),
    );
  }

  processDefinitionDeploy(environment: string, file: Blob, request: DeployProcessDefinitionRequest, ..._: unknown[]) {
    const formData = new FormData();

    formData.append('file', file);

    formData.append('request', new Blob([JSON.stringify(request)], { type: 'application/json' }));

    return this.http.postFormData<ApiResponse<ProcessDefinitionDetailResponse>>(
      `${this.root}/deploy`,
      formData,
      this.opts(environment),
    );
  }

  processDefinitionDiffVersions(env: string, id: string, fromVersion: number, toVersion: number, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<VersionDiffResponse>>(
      `${this.root}/${encodeURIComponent(id)}/versions/diff`,
      this.opts(env, { fromVersion, toVersion }),
    );
  }

  processDefinitionGetById(env: string, id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ProcessDefinitionDetailResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.opts(env),
    );
  }

  processDefinitionGetVersion(env: string, id: string, versionNumber: number, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ProcessDefinitionVersionResponse>>(
      `${this.root}/${encodeURIComponent(id)}/versions/${versionNumber}`,
      this.opts(env),
    );
  }

  processDefinitionList(env: string, query: ProcessDefinitionListQuery) {
    return this.http.getJson<PageResponse<ProcessDefinitionListItemResponse>>(
      this.root,
      this.opts(env, {
        page: query.page,
        pageSize: query.pageSize,
        search: query.search,
        status: query.status,
        ownerTeamId: query.ownerTeamId,
        tags: query.tags,
        sortBy: query.sortBy,
        sortDir: query.sortDir,
      }),
    );
  }

  processDefinitionListMasterTags(env: string, page?: number, pageSize?: number, search?: string, ..._: unknown[]) {
    return this.http.getJson<PageResponse<TagsMasterResponse>>(
      `${this.root}/tags-master`,
      this.opts(env, { page, pageSize, search }),
    );
  }

  processDefinitionListReferencedTopics(env: string, id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<Array<ReferencedTopicResponse>>>(
      `${this.root}/${encodeURIComponent(id)}/topics`,
      this.opts(env),
    );
  }

  processDefinitionLookupActiveDefinitions(env: string, processKey?: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<Array<ProcessDefinitionLookupResponse>>>(
      '/api/v1/lookup',
      this.opts(env, { processKey }),
    );
  }

  processDefinitionMigrate(env: string, id: string, body: MigrateProcessDefinitionRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<BackgroundJobResponse>, MigrateProcessDefinitionRequest>(
      `${this.root}/${encodeURIComponent(id)}/migrate`,
      body,
      this.opts(env),
    );
  }

  processDefinitionMigratePreflight(
    env: string,
    id: string,
    bpmnFile: Blob,
    request: MigratePreflightRequest,
    ..._: unknown[]
  ) {
    const form = new FormData();
    form.append('bpmn_file', bpmnFile);
    form.append('request', new Blob([JSON.stringify(request)], { type: 'application/json' }));
    return this.http.postFormData<ApiResponse<MigratePreflightResponse>>(
      `${this.root}/${encodeURIComponent(id)}/migrate/preflight`,
      form,
      this.opts(env),
    );
  }

  processDefinitionSuspend(env: string, id: string, body: SuspendProcessDefinitionRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessDefinitionResponse>, SuspendProcessDefinitionRequest>(
      `${this.root}/${encodeURIComponent(id)}/suspend`,
      body,
      this.opts(env),
    );
  }

  processDefinitionUnarchive(env: string, id: string, body: UnarchiveProcessDefinitionRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessDefinitionResponse>, UnarchiveProcessDefinitionRequest>(
      `${this.root}/${encodeURIComponent(id)}/unarchive`,
      body,
      this.opts(env),
    );
  }

  processDefinitionUpdateMetadata(env: string, id: string, body: UpdateMetadataRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<ProcessDefinitionResponse>, UpdateMetadataRequest>(
      `${this.root}/${encodeURIComponent(id)}/metadata`,
      body,
      this.opts(env),
    );
  }

  processDefinitionValidate(environment: string, request: ValidateBpmnRequest) {
    return this.http.postJson<ApiResponse<ValidateBpmnResponse>, ValidateBpmnRequest>(
      `${this.root}/validate`,
      request,
      this.opts(environment),
    );
  }

  processDefinitionTriggerBpmnReview(env: string, versionId: string) {
    return this.http.postJson<ApiResponse<BpmnReview>>(
      `/api/v1/selfhealing/bpmn-review/versions/${encodeURIComponent(versionId)}/reviews`,
      {},
      this.opts(env),
    );
  }

  processDefinitionGetBpmnReview(env: string, reviewId: string) {
    return this.http.getJson<ApiResponse<BpmnReview>>(
      `/api/v1/selfhealing/bpmn-review/reviews/${encodeURIComponent(reviewId)}`,
      this.opts(env),
    );
  }

  processDefinitionListBpmnReviews(env: string, versionId: string) {
    return this.http.getJson<ApiResponse<BpmnReview[]>>(
      `/api/v1/selfhealing/bpmn-review/versions/${encodeURIComponent(versionId)}/reviews`,
      this.opts(env),
    );
  }

  processDefinitionAcceptFinding(env: string, findingId: string, body: ReviewFindingRequest) {
    return this.http.postJson<ApiResponse<BpmnFinding>, ReviewFindingRequest>(
      `/api/v1/selfhealing/bpmn-review/findings/${encodeURIComponent(findingId)}/accept`,
      body,
      this.opts(env),
    );
  }

  processDefinitionDismissFinding(env: string, findingId: string, body: ReviewFindingRequest) {
    return this.http.postJson<ApiResponse<BpmnFinding>, ReviewFindingRequest>(
      `/api/v1/selfhealing/bpmn-review/findings/${encodeURIComponent(findingId)}/dismiss`,
      body,
      this.opts(env),
    );
  }

  processDefinitionPreviewPatch(env: string, findingId: string, currentXml?: string) {
    return this.http.postJson<ApiResponse<PreviewPatchResponse>>(
      `/api/v1/selfhealing/bpmn-review/findings/${encodeURIComponent(findingId)}/preview-patch`,
      currentXml ? { currentXml } : {},
      this.opts(env),
    );
  }
  processDefinitionPreviewFullPatch(env: string, reviewId: string) {
    return this.http.postJson<ApiResponse<FullPatchResponse>>(
      `/api/v1/selfhealing/bpmn-review/reviews/${encodeURIComponent(reviewId)}/preview-full-patch`,
      {},
      this.opts(env),
    );
  }
}
