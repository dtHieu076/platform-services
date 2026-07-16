import { Injectable, inject } from "@angular/core";
import { AuditLogService } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

export interface AuditLogFilter {
  page?: number; pageSize?: number;
  actorUserId?: string; action?: string; resourceType?: string;
  createdAfter?: string; createdBefore?: string;
}

@Injectable({ providedIn: "root" })
export class AuditLogFacade {
  private readonly api = inject(AuditLogService);
  private readonly env = inject(EnvContextService);

  // US-051: query audit logs
  list(f: AuditLogFilter = {}) {
    return this.api.auditLogList(this.env.current(), f.page ?? 1, f.pageSize ?? 20,
      f.actorUserId, f.action, f.resourceType, f.createdAfter, f.createdBefore);
  }

  // TODO backend: POST /reports/export with scope=audit - export CSV for compliance
}