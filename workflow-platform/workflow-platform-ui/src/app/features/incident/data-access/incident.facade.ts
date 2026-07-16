import { Injectable, inject } from "@angular/core";
import {
  IncidentService,
  BulkRetryIncidentRequest, ResolveIncidentRequest, RetryIncidentRequest
} from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

export interface IncidentFilter {
  page?: number; pageSize?: number; status?: string;
  processDefinitionId?: string; topicId?: string; incidentType?: string;
  createdAfter?: string; createdBefore?: string; sortBy?: string; sortDir?: string;
}

@Injectable({ providedIn: "root" })
export class IncidentFacade {
  private readonly api = inject(IncidentService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-025: list incidents
  list(f: IncidentFilter = {}) {
    return this.api.incidentList(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.processDefinitionId, f.topicId, f.incidentType,
      f.createdAfter, f.createdBefore, f.sortBy, f.sortDir);
  }

  // US-026: detail (root cause, comments, related job)
  getById(id: string) { return this.api.incidentGetById(this.e(), id); }

  // US-027: retry single
  retry(id: string, request?: RetryIncidentRequest) {
    return this.api.incidentRetry(this.e(), id, request);
  }

  // US-028: bulk retry (sync if <=100, async job if >100)
  bulkRetry(request: BulkRetryIncidentRequest) {
    return this.api.incidentBulkRetry(this.e(), request);
  }

  // US-029: resolve manually (platform-only, no Zeebe call)
  resolve(id: string, request: ResolveIncidentRequest) {
    return this.api.incidentResolve(this.e(), id, request);
  }

  // TODO backend: POST /incidents/{id}/comments - add comment (US-026 mentions comment history)
  // addComment(id: string, comment: string) {}
}