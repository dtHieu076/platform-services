import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import {
  ExportConfigRequest,
  RestoreConfigRequest,
  UpdateSystemConfigRequest,
  ExportConfigResponse,
  SystemConfigResponse,
  PipelineStatsResponse,
  BatchConfigView,
  PartitionAssignmentView,
  ResizeResult,
  DeadLetterItem,
} from '../models';
import { ApiResponse } from '../../../../share/contracts/http';

@Injectable({ providedIn: 'root' })
export class SystemConfigService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/system/configs';
  private readonly pipelineRoot = '/api/v1/zeebe-export/pipeline';

  private options() {
    return { environment: this.env.current() };
  }

  // ============================================================
  // SYSTEM CONFIG
  // ============================================================

  update(request: UpdateSystemConfigRequest) {
    return this.http.putJson<ApiResponse<SystemConfigResponse>, UpdateSystemConfigRequest>(
      this.root,
      request,
      this.options(),
    );
  }

  export(request: ExportConfigRequest = {}) {
    return this.http.postJson<ApiResponse<ExportConfigResponse>, ExportConfigRequest>(
      `${this.root}/export`,
      request,
      this.options(),
    );
  }

  restore(request: RestoreConfigRequest) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>, RestoreConfigRequest>(
      `${this.root}/restore`,
      request,
      this.options(),
    );
  }

  // ============================================================
  // PIPELINE ADMIN
  // ============================================================

  pipelineStats() {
    return this.http.getJson<ApiResponse<PipelineStatsResponse>>(`${this.pipelineRoot}/stats`, this.options());
  }

  pipelinePartitions() {
    return this.http.getJson<ApiResponse<PartitionAssignmentView>>(`${this.pipelineRoot}/partitions`, this.options());
  }

  resizePartitions(physicalShardCount: number) {
    return this.http.putJson<ApiResponse<ResizeResult>, Record<string, never>>(
      `${this.pipelineRoot}/partitions/resize?physicalShardCount=${physicalShardCount}`,
      {},
      this.options(),
    );
  }

  batchConfig() {
    return this.http.getJson<ApiResponse<BatchConfigView>>(`${this.pipelineRoot}/batch`, this.options());
  }

  updateBatchConfig(params: { size?: number; lingerMs?: number; maxBatchBytes?: number }) {
    const qs = new URLSearchParams();
    if (params.size != null) qs.set('size', String(params.size));
    if (params.lingerMs != null) qs.set('lingerMs', String(params.lingerMs));
    if (params.maxBatchBytes != null) qs.set('maxBatchBytes', String(params.maxBatchBytes));

    return this.http.putJson<ApiResponse<BatchConfigView>, Record<string, never>>(
      `${this.pipelineRoot}/batch?${qs.toString()}`,
      {},
      this.options(),
    );
  }

  deadLetters(limit = 50) {
    return this.http.getJson<ApiResponse<DeadLetterItem[]>>(
      `${this.pipelineRoot}/dead-letters?limit=${limit}`,
      this.options(),
    );
  }
}
