import { PageResponse } from '../../../share/contracts/http';
import { inject, Injectable } from '@angular/core';
import { TypedHttpClient } from '../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../core/context/env-context.service';
import { AuditLogResponse } from '../models';

export interface AuditLogQuery {
  page?: number;
  pageSize?: number;
  actorUserId?: string;
  action?: string;
  resourceType?: string;
  resourceId?: string;
  createdAfter?: string;
  createdBefore?: string;
}

@Injectable({ providedIn: 'root' })
export class AuditLogService {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);
  private readonly path = '/api/v1/audit-logs';

  list(query: AuditLogQuery = {}) {
    return this.http.getJson<PageResponse<AuditLogResponse>>(this.path, {
      environment: this.env.current(),
      params: {
        page: query.page ?? 1,
        pageSize: query.pageSize ?? 20,
        actorUserId: query.actorUserId,
        action: query.action,
        resourceType: query.resourceType,
        resourceId: query.resourceId,
        createdAfter: query.createdAfter,
        createdBefore: query.createdBefore,
      },
    });
  }
}
