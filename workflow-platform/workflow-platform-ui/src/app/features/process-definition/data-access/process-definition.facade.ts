import { Injectable, inject } from "@angular/core";
import {
  ProcessDefinitionService,
  ArchiveProcessDefinitionRequest, ChangeOwnerRequest, DeployProcessDefinitionRequest,
  MigrateProcessDefinitionRequest, SuspendProcessDefinitionRequest, UpdateMetadataRequest
} from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

export interface ProcessDefinitionFilter {
  page?: number; pageSize?: number; status?: string; teamId?: string;
  search?: string; tags?: string[]; sortBy?: string; sortDir?: string;
}

@Injectable({ providedIn: "root" })
export class ProcessDefinitionFacade {
  private readonly api = inject(ProcessDefinitionService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-002: list
  list(f: ProcessDefinitionFilter = {}) {
    return this.api.processDefinitionList(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.teamId, f.search, f.tags, f.sortBy, f.sortDir);
  }

  // US-003: detail (+ optional bpmn xml + versions)
  getById(id: string, opts: { includeBpmn?: boolean; includeVersions?: boolean } = {}) {
    return this.api.processDefinitionGetById(this.e(), id, opts.includeBpmn, opts.includeVersions);
  }

  // US-009: validate BPMN (dry-run)
  validate(file: Blob) { return this.api.processDefinitionValidate(this.e(), file); }

  // US-001, US-004: deploy new BPMN / new version
  deploy(file: Blob, request?: DeployProcessDefinitionRequest) {
    return this.api.processDefinitionDeploy(this.e(), file, request!);
  }

  // US-005: suspend
  suspend(id: string, request?: SuspendProcessDefinitionRequest) {
    return this.api.processDefinitionSuspend(this.e(), id, request);
  }

  // US-005: activate
  activate(id: string) { return this.api.processDefinitionActivate(this.e(), id); }

  // US-007: archive (soft delete)
  archive(id: string, request: ArchiveProcessDefinitionRequest) {
    return this.api.processDefinitionArchive(this.e(), id, request);
  }

  // US-008: change owner team
  changeOwner(id: string, request: ChangeOwnerRequest) {
    return this.api.processDefinitionChangeOwner(this.e(), id, request);
  }

  // US-006: diff two versions
  diffVersions(id: string, fromVersion: number, toVersion: number) {
    return this.api.processDefinitionDiffVersions(this.e(), id, fromVersion, toVersion);
  }

  // US-010: migrate running instances (returns BackgroundJob)
  migrateInstances(id: string, request: MigrateProcessDefinitionRequest) {
    return this.api.processDefinitionMigrate(this.e(), id, request);
  }

  // US-012: update metadata (description, tags)
  updateMetadata(id: string, request: UpdateMetadataRequest) {
    return this.api.processDefinitionUpdateMetadata(this.e(), id, request);
  }

  listReferencedTopics(id: string) {
    return this.api.processDefinitionListReferencedTopics(this.e(), id);
  }

  // Preflight migration (dùng cho US-004 Scenario 4)
  migratePreflight(id: string, file: Blob, targetVersion?: number) {
    return this.api.processDefinitionMigratePreflight(this.e(), id, file, { targetVersion });
  }

  // Version XML retrieval
  getVersion(id: string, versionNumber: number) {
    return this.api.processDefinitionGetVersion(this.e(), id, versionNumber);
  }
}