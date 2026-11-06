import { inject, Injectable } from '@angular/core';

import { EnvContextService } from '../../../core/context/env-context.service';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../share/contracts/http';
import type { FailureSeverity } from '../models';

export interface ProcessDefinitionOption {
  readonly id: string;
  readonly processKey: string;
  readonly processName: string;
  readonly latestVersion: number;
}

export interface ElementHeat {
  readonly elementId: string;
  readonly failureCount: number;
  readonly openCount: number;
  readonly instanceCount: number;
  readonly severity: FailureSeverity;
}

export interface HeatmapQuery {
  readonly processDefinitionId: string;
  readonly from?: string;
  readonly to?: string;
  readonly severity?: readonly FailureSeverity[];
}

@Injectable({ providedIn: 'root' })
export class ProcessMapService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);

  private opts(params?: Record<string, string | number | boolean | string[] | undefined>) {
    return { environment: this.env.current(), params };
  }

  // ASSUMED-CONTRACT: GET /api/v1/process-definitions?status=active
  listActiveDefinitions() {
    return this.http.getJson<ApiResponse<ProcessDefinitionOption[]>>(
      '/api/v1/process-definitions',
      this.opts({ status: 'active', page: 1, pageSize: 200, sortBy: 'name', sortDir: 'asc' }),
    );
  }

  // ASSUMED-CONTRACT: GET /api/v1/process-definitions/{id}/bpmn  (XML)
  getBpmnXml(processDefinitionId: string) {
    return this.http.getXml(`/api/v1/process-definitions/${encodeURIComponent(processDefinitionId)}/bpmn`, this.opts());
  }

  // ASSUMED-CONTRACT: GET /api/v1/selfhealing/failures/heatmap
  getHeatmap(query: HeatmapQuery) {
    return this.http.getJson<ApiResponse<ElementHeat[]>>(
      '/api/v1/selfhealing/failures/heatmap',
      this.opts({
        processDefinitionId: query.processDefinitionId,
        from: query.from,
        to: query.to,
        severity: query.severity as string[] | undefined,
      }),
    );
  }
}
