import { Injectable, inject } from "@angular/core";
import { SystemLogService } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

export interface SystemLogFilter {
  page?: number; pageSize?: number; level?: string; module?: string;
  search?: string; from?: string; to?: string;
}

@Injectable({ providedIn: "root" })
export class SystemLogFacade {
  private readonly api = inject(SystemLogService);
  private readonly env = inject(EnvContextService);

  // US-047: query platform logs
  list(f: SystemLogFilter = {}) {
    return this.api.systemLogList(this.env.current(), f.page ?? 1, f.pageSize ?? 50,
      f.level, f.module, f.search, f.from, f.to);
  }

  // TODO backend: WebSocket/SSE endpoint for live tail
}