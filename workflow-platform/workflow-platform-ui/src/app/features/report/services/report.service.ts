import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { ExportReportRequest, ProcessPerformanceResponse, ServicePerformanceResponse } from '../models';
import { ApiResponse } from '../../../share/contracts/http';
export interface ProcessPerformanceQuery {
  processDefinitionId?: string;
  from?: string;
  to?: string;
}

export interface ServicePerformanceQuery {
  from?: string;
  to?: string;
}

@Injectable({ providedIn: 'root' })
export class ReportService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/reports';
  private options(params?: Record<string, string | undefined>) {
    return { environment: this.env.current(), params };
  }

  processPerformance(query: ProcessPerformanceQuery = {}) {
    return this.http.getJson<ApiResponse<Array<ProcessPerformanceResponse>>>(
      `${this.root}/process-performance`,
      this.options({ processDefinitionId: query.processDefinitionId, from: query.from, to: query.to }),
    );
  }

  servicePerformance(query: ServicePerformanceQuery = {}) {
    return this.http.getJson<ApiResponse<Array<ServicePerformanceResponse>>>(
      `${this.root}/service-performance`,
      this.options({ from: query.from, to: query.to }),
    );
  }

  export(request: ExportReportRequest) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>, ExportReportRequest>(
      `${this.root}/export`, request, this.options(),
    );
  }
}
