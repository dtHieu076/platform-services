import { Injectable, inject } from "@angular/core";
import { JobService } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

export interface JobFilter {
  page?: number; pageSize?: number; status?: string[];
  topicId?: string; topicName?: string; processDefinitionId?: string;
  processInstanceId?: string; lockedByServiceId?: string;
  createdAfter?: string; createdBefore?: string; sortBy?: string; sortDir?: string;
}

@Injectable({ providedIn: "root" })
export class JobFacade {
  private readonly api = inject(JobService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-024, US-032: list jobs
  list(f: JobFilter = {}) {
    return this.api.jobList(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.topicId, f.topicName, f.processDefinitionId, f.processInstanceId,
      f.lockedByServiceId, f.createdAfter, f.createdBefore, f.sortBy, f.sortDir);
  }

  // TODO backend: GET /jobs/{id} - detail with variables, stack trace, retry history
  // getById(id: string) {}
}