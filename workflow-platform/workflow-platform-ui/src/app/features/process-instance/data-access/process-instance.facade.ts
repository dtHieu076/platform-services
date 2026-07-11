import { Injectable, inject } from "@angular/core";
import {
  ProcessInstanceService,
  MoveTokenRequest, StartProcessInstanceRequest,
  TerminateProcessInstanceRequest, UpdateVariableRequest
} from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

export interface ProcessInstanceFilter {
  page?: number; pageSize?: number; status?: string[];
  processDefinitionId?: string; processKey?: string; businessKey?: string;
  startedByServiceId?: string; startedAfter?: string; startedBefore?: string;
  hasIncident?: boolean; sortBy?: string; sortDir?: string;
}

@Injectable({ providedIn: "root" })
export class ProcessInstanceFacade {
  private readonly api = inject(ProcessInstanceService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-015: list instances
  list(f: ProcessInstanceFilter = {}) {
    return this.api.list6(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.processDefinitionId, f.processKey, f.businessKey,
      f.startedByServiceId, f.startedAfter, f.startedBefore,
      f.hasIncident, f.sortBy, f.sortDir);
  }

  // US-016: detail (+ variables + active elements)
  getById(id: string, opts: { includeVariables?: boolean; includeActiveElements?: boolean } = {}) {
    return this.api.getById3(this.e(), id, opts.includeVariables ?? true, opts.includeActiveElements ?? true);
  }

  // US-020: full history timeline
  getHistory(id: string) { return this.api.getHistory(this.e(), id); }

  // US-013, US-014: start instance
  start(request: StartProcessInstanceRequest) { return this.api.start(this.e(), request); }

  // US-17: soft suspend
  suspend(id: string) { return this.api.suspend(this.e(), id); }

  // US-18: resume
  resume(id: string) { return this.api.resume(this.e(), id); }

  // US-19: terminate (permanent cancel)
  terminate(id: string, request: TerminateProcessInstanceRequest) {
    return this.api.terminate(this.e(), id, request);
  }

  // US-21: override variable (RISK: needs confirm=true + reason)
  updateVariable(id: string, request: UpdateVariableRequest) {
    return this.api.updateVariable(this.e(), id, request);
  }

  // US-22: manual token move (HIGHEST RISK: needs confirm=true + reason)
  moveToken(id: string, request: MoveTokenRequest) {
    return this.api.moveToken(this.e(), id, request);
  }

  // TODO backend: POST /process-instances/bulk-terminate
  // bulkTerminate(filter: ProcessInstanceFilter, reason: string) {}
}