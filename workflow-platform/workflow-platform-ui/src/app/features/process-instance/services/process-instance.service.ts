import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import {
  BulkTerminatePreviewRequest,
  BulkTerminateProcessInstanceRequest,
  MoveTokenRequest,
  StartProcessInstanceRequest,
  TerminateProcessInstanceRequest,
  UpdateVariableRequest,
  BulkTerminatePreviewResponse,
  BulkTerminateResponse,
  BpmnTargetElementResponse,
  ProcessInstanceDetailResponse,
  ProcessInstanceHistoryResponse,
  ProcessInstanceResponse,
  ProcessInstanceSummaryResponse,
  ProcessInstanceListItemResponse,
  ElementHistoryItem,
  VariableHistoryItem,
  IncidentHistoryItem,
  AdminActionItem,
  ProcessInstanceTimelineResponse,
} from '../models';
import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { TokenMoveItem } from '../process-instance-history/types/process-instance-history.state';
@Injectable({ providedIn: 'root' })
export class ProcessInstanceService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/process-instances';
  private opts(environment: string, params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment, params };
  }
  processInstanceBulkTerminate(env: string, body: BulkTerminateProcessInstanceRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<BulkTerminateResponse>, BulkTerminateProcessInstanceRequest>(
      `${this.root}/bulk-terminate`,
      body,
      this.opts(env),
    );
  }
  processInstanceExportListCsv(
    env: string,
    status?: string[],
    processDefinitionId?: string,
    startedAfter?: string,
    startedBefore?: string,
    ..._: unknown[]
  ) {
    return this.http.getJson<object>(
      `${this.root}/export`,
      this.opts(env, { status, processDefinitionId, startedAfter, startedBefore }),
    );
  }
  processInstanceGetBpmnXml(env: string, id: string, ..._: unknown[]) {
    return this.http.getXml(`${this.root}/${encodeURIComponent(id)}/bpmn`, this.opts(env));
  }
  getBpmnXml(id: string, environment: string) {
    return this.processInstanceGetBpmnXml(environment, id);
  }
  processInstanceGetById(
    env: string,
    id: string,
    includeVariables?: boolean,
    includeActiveElements?: boolean,
    ..._: unknown[]
  ) {
    return this.http.getJson<ApiResponse<ProcessInstanceDetailResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      this.opts(env, { includeVariables, includeActiveElements }),
    );
  }
  processInstanceGetHistory(env: string, id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ProcessInstanceHistoryResponse>>(
      `${this.root}/${encodeURIComponent(id)}/history`,
      this.opts(env),
    );
  }
  processInstanceGetMovableTargetElements(env: string, id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<Array<BpmnTargetElementResponse>>>(
      `${this.root}/${encodeURIComponent(id)}/target-elements`,
      this.opts(env),
    );
  }
  processInstanceGetSummary(env: string, id: string, ..._: unknown[]) {
    return this.http.getJson<ApiResponse<ProcessInstanceSummaryResponse>>(
      `${this.root}/${encodeURIComponent(id)}/summary`,
      this.opts(env),
    );
  }
  processInstanceList(
    env: string,
    page?: number,
    pageSize?: number,
    status?: string[],
    processDefinitionId?: string,
    processKey?: string,
    businessKey?: string,
    startedByServiceId?: string,
    startedAfter?: string,
    startedBefore?: string,
    hasIncident?: boolean,
    sortBy?: string,
    sortDir?: string,
    ..._: unknown[]
  ) {
    return this.http.getJson<PageResponse<ProcessInstanceListItemResponse>>(
      this.root,
      this.opts(env, {
        page,
        pageSize,
        status,
        processDefinitionId,
        processKey,
        businessKey,
        startedByServiceId,
        startedAfter,
        startedBefore,
        hasIncident,
        sortBy,
        sortDir,
      }),
    );
  }
  processInstanceMoveToken(env: string, id: string, body: MoveTokenRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>, MoveTokenRequest>(
      `${this.root}/${encodeURIComponent(id)}/move-token`,
      body,
      this.opts(env),
    );
  }

  processInstanceGetTimeline(
    env: string,
    id: string,
    params: {
      from?: string;
      to?: string;
      eventTypes?: string[];
      page?: number;
      pageSize?: number;
    } = {},
  ) {
    return this.http.getJson<ApiResponse<ProcessInstanceTimelineResponse>>(
      `${this.root}/${encodeURIComponent(id)}/timeline`,
      this.opts(env, {
        from: params.from,
        to: params.to,
        eventTypes: params.eventTypes,
        page: params.page ?? 1,
        pageSize: params.pageSize ?? 50,
      }),
    );
  }

  processInstancePreviewBulkTerminate(env: string, body: BulkTerminatePreviewRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<BulkTerminatePreviewResponse>, BulkTerminatePreviewRequest>(
      `${this.root}/bulk-terminate/preview`,
      body,
      this.opts(env),
    );
  }
  processInstanceResume(env: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessInstanceResponse>>(
      `${this.root}/${encodeURIComponent(id)}/resume`,
      {},
      this.opts(env),
    );
  }
  processInstanceStart(env: string, body: StartProcessInstanceRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessInstanceResponse>, StartProcessInstanceRequest>(
      this.root,
      body,
      this.opts(env),
    );
  }
  processInstanceSuspend(env: string, id: string, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessInstanceResponse>>(
      `${this.root}/${encodeURIComponent(id)}/suspend`,
      {},
      this.opts(env),
    );
  }
  processInstanceTerminate(env: string, id: string, body: TerminateProcessInstanceRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<ProcessInstanceResponse>, TerminateProcessInstanceRequest>(
      `${this.root}/${encodeURIComponent(id)}/terminate`,
      body,
      this.opts(env),
    );
  }
  processInstanceUpdateVariable(env: string, id: string, body: UpdateVariableRequest, ..._: unknown[]) {
    return this.http.putJson<ApiResponse<Record<string, unknown>>, UpdateVariableRequest>(
      `${this.root}/${encodeURIComponent(id)}/variables`,
      body,
      this.opts(env),
    );
  }

  // ... trong class ProcessInstanceService:

  /**
   * US-016/S3: Load một trang Element History.
   * Endpoint: GET /api/v1/process-instances/{id}/history/elements
   */
  processInstanceGetElementHistory(
    env: string,
    id: string,
    page: number,
    pageSize: number,
    sortBy?: string,
    sortDir?: 'asc' | 'desc',
  ) {
    return this.http.getJson<PageResponse<ElementHistoryItem>>(
      `${this.root}/${encodeURIComponent(id)}/history/elements`,
      this.opts(env, { page, pageSize, sortBy, sortDir }),
    );
  }

  /**
   * US-016/S3: Load một trang Variable History.
   * Endpoint: GET /api/v1/process-instances/{id}/history/variables
   */
  processInstanceGetVariableHistory(
    env: string,
    id: string,
    page: number,
    pageSize: number,
    sortBy?: string,
    sortDir?: 'asc' | 'desc',
  ) {
    return this.http.getJson<PageResponse<VariableHistoryItem>>(
      `${this.root}/${encodeURIComponent(id)}/history/variables`,
      this.opts(env, { page, pageSize, sortBy, sortDir }),
    );
  }

  /**
   * US-016/S3: Load một trang Incident History.
   * Endpoint: GET /api/v1/process-instances/{id}/history/incidents
   */
  processInstanceGetIncidentHistory(
    env: string,
    id: string,
    page: number,
    pageSize: number,
    sortBy?: string,
    sortDir?: 'asc' | 'desc',
  ) {
    return this.http.getJson<PageResponse<IncidentHistoryItem>>(
      `${this.root}/${encodeURIComponent(id)}/history/incidents`,
      this.opts(env, { page, pageSize, sortBy, sortDir }),
    );
  }

  /**
   * US-016/S3: Load một trang Admin Actions.
   * Endpoint: GET /api/v1/process-instances/{id}/history/admin-actions
   */
  processInstanceGetAdminActions(
    env: string,
    id: string,
    page: number,
    pageSize: number,
    sortBy?: string,
    sortDir?: 'asc' | 'desc',
  ) {
    return this.http.getJson<PageResponse<AdminActionItem>>(
      `${this.root}/${encodeURIComponent(id)}/history/admin-actions`,
      this.opts(env, { page, pageSize, sortBy, sortDir }),
    );
  }

  /**
   * US-016/S4: Load token moves (không phân trang).
   * Endpoint: GET /api/v1/process-instances/{id}/history/token-moves
   */
  processInstanceGetTokenMoves(env: string, id: string) {
    return this.http.getJson<ApiResponse<TokenMoveItem[]>>(
      `${this.root}/${encodeURIComponent(id)}/history/token-moves`,
      this.opts(env),
    );
  }
}
