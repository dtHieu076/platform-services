import { Injectable, inject } from "@angular/core";
import {
  IntegrationService,
  IssueCredentialRequest,
  RegisterServiceRequest,
  UpdateServiceRequest,
  UpdateTopicPermissionsRequest
} from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";
import { of } from "rxjs";

@Injectable({ providedIn: "root" })
export class ServiceFacade {
  private readonly api = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // === Existing methods (giữ nguyên) ===

  list(page = 1, pageSize = 20, status?: string, ownerTeamId?: string, search?: string, connectionStatus?: string) {
    return this.api.integrationList(this.e(), page, pageSize, status, ownerTeamId);
  }

  getById(id: string, statsFrom?: string, statsTo?: string) {
    return this.api.integrationGetById(this.e(), id, statsFrom, statsTo);
  }

  register(request: RegisterServiceRequest) {
    return this.api.integrationRegister(this.e(), request);
  }

  update(id: string, request: UpdateServiceRequest) {
    return this.api.integrationUpdate(this.e(), id, request);
  }

  issueCredential(id: string, request: IssueCredentialRequest) {
    return this.api.integrationIssueCredential(this.e(), id, request);
  }

  updateTopicPermissions(id: string, request: UpdateTopicPermissionsRequest) {
    return this.api.integrationUpdateTopicPermissions(this.e(), id, request);
  }

  healthCheck(id: string) {
    return this.api.integrationHealthCheck(this.e(), id);
  }

  revokeCredential(id: string, credId: string, reason: string) {
    return this.api.integrationRevokeCredential(this.e(), id, credId);
  }

  unregisterService(id: string, reason: string, confirmId: string) {
    return this.api.integrationUnregisterService(this.e(), id);
  }

  suspend(id: string, reason: string) {
    return this.api.integrationSuspendService(this.e(), id, { reason });
  }

  activate(id: string) {
    return this.api.integrationActivateService(this.e(), id);
  }

  updateProcessPermissions(id: string, req: any) {
    return this.api.integrationUpdateProcessPermissions(this.e(), id, req);
  }

  existsByName(name: string) {
    return of({ success: true, data: { exists: false } });
  }
  bulkSuspend(serviceIds: string[], reason: string) {
    return of({ success: true, data: {} });
  }
}