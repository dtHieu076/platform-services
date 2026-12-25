import { ApiResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import {
  DashboardOverviewResponse,
  PartitionAssignmentView,
  PipelineStatsResponse,
  ProjectionPendingResponse,
} from '../models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);

  overview() {
    return this.http.getJson<ApiResponse<DashboardOverviewResponse>>('/api/v1/dashboard/overview', {
      environment: this.env.current(),
    });
  }

  pipelineStats() {
    return this.http.getJson<ApiResponse<PipelineStatsResponse>>('/api/v1/zeebe-export/pipeline/stats', {
      environment: this.env.current(),
    });
  }

  pipelinePartitions() {
    return this.http.getJson<ApiResponse<PartitionAssignmentView>>('/api/v1/zeebe-export/pipeline/partitions', {
      environment: this.env.current(),
    });
  }

  projectionPending() {
    return this.http.getJson<ApiResponse<ProjectionPendingResponse>>(
      '/api/v1/zeebe-export/pipeline/projection-pending',
      { environment: this.env.current() },
    );
  }
}
