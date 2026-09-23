import { ApiResponse, PageResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { JobResponse } from '../models';

export interface JobQuery {
  page?: number;
  pageSize?: number;
  status?: string[];
  topicId?: string;
  topicName?: string;
  processDefinitionId?: string;
  processInstanceId?: string;
  lockedByServiceId?: string;
  createdAfter?: string;
  createdBefore?: string;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

@Injectable({ providedIn: 'root' })
export class JobService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly root = '/api/v1/jobs';

  list(query: JobQuery = {}) {
    return this.http.getJson<PageResponse<JobResponse>>(this.root, {
      environment: this.env.current(),
      params: {
        page: query.page ?? 1,
        pageSize: query.pageSize ?? 20,
        status: query.status,
        topicId: query.topicId,
        topicName: query.topicName,
        processDefinitionId: query.processDefinitionId,
        processInstanceId: query.processInstanceId,
        lockedByServiceId: query.lockedByServiceId,
        createdAfter: query.createdAfter,
        createdBefore: query.createdBefore,
        sortBy: query.sortBy,
        sortDir: query.sortDir,
      },
    });
  }

  getById(id: string) {
    return this.http.getJson<ApiResponse<JobResponse>>(
      `${this.root}/${encodeURIComponent(id)}`,
      { environment: this.env.current() },
    );
  }
}
