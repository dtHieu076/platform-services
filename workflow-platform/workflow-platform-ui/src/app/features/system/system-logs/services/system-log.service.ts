import { PageResponse } from '../../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../core/context/env-context.service';

export interface SystemLogQuery {
  page?: number;
  pageSize?: number;
  level?: string;
  module?: string;
  search?: string;
  from?: string;
  to?: string;
}

@Injectable({ providedIn: 'root' })
export class SystemLogService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly path = '/api/v1/system/logs';

  list(query: SystemLogQuery = {}) {
    return this.http.getJson<PageResponse<{ [key: string]: object; }>>(this.path, {
      environment: this.env.current(),
      params: {
        page: query.page ?? 1,
        pageSize: query.pageSize ?? 20,
        level: query.level,
        module: query.module,
        search: query.search,
        from: query.from,
        to: query.to,
      },
    });
  }
}
