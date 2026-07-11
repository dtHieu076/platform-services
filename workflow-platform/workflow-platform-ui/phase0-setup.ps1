$ErrorActionPreference = "Stop"
$root = Get-Location
$OutputEncoding = New-Object System.Text.UTF8Encoding($false)

function Write-Section($title) { Write-Host ""; Write-Host "=== $title ===" -ForegroundColor Cyan }
function New-FileWithContent {
  param([string]$Path, [string]$Content)
  $fullPath = Join-Path $root $Path
  $dir = Split-Path -Parent $fullPath
  if ($dir -and -not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
  [System.IO.File]::WriteAllText($fullPath, $Content, [System.Text.UTF8Encoding]::new($false))
  Write-Host "  + $Path" -ForegroundColor Green
}

Write-Section "Foundation: Env Context + Shared Cache extend"

New-FileWithContent "src/app/core/context/env-context.service.ts" @'
import { Injectable, signal } from "@angular/core";

const KEY = "active_env";

/**
 * Env hien tai (dev/staging/prod).
 * Moi Facade su dung env.current() de goi API can X-Environment header.
 */
@Injectable({ providedIn: "root" })
export class EnvContextService {
  private readonly _current = signal<string>(this.read());
  readonly current = this._current.asReadonly();

  set(env: string): void {
    localStorage.setItem(KEY, env);
    this._current.set(env);
  }

  private read(): string {
    try { return localStorage.getItem(KEY) || "dev"; } catch { return "dev"; }
  }
}
'@

New-FileWithContent "src/app/core/cache/shared-cache.service.ts" @'
import { Injectable, inject, signal, computed } from "@angular/core";
import { Observable, of, tap, map } from "rxjs";
import {
  TeamService, TeamResponse,
  UserService, UserResponse,
  TopicService, TopicResponse
} from "../api";
import { EnvContextService } from "../context/env-context.service";

interface Entry<T> { data: T[]; loadedAt: number | null; loading: boolean; }
const empty = <T>(): Entry<T> => ({ data: [], loadedAt: null, loading: false });

/**
 * Cache tham chieu dung chung. TTL 5 phut.
 * Component picker chi can goi ensureXxx().
 */
@Injectable({ providedIn: "root" })
export class SharedCacheService {
  private readonly teamApi = inject(TeamService);
  private readonly userApi = inject(UserService);
  private readonly topicApi = inject(TopicService);
  private readonly env = inject(EnvContextService);
  private readonly TTL = 5 * 60 * 1000;

  private readonly _teams = signal<Entry<TeamResponse>>(empty());
  private readonly _users = signal<Entry<UserResponse>>(empty());
  private readonly _topics = signal<Entry<TopicResponse>>(empty());

  readonly teams = computed(() => this._teams().data);
  readonly users = computed(() => this._users().data);
  readonly topics = computed(() => this._topics().data);
  readonly teamsLoading = computed(() => this._teams().loading);
  readonly usersLoading = computed(() => this._users().loading);
  readonly topicsLoading = computed(() => this._topics().loading);

  ensureTeams(force = false): Observable<TeamResponse[]> {
    return this.ensure(this._teams, force, () =>
      this.teamApi.list3(1, 1000).pipe(map(r => r.data || [])));
  }
  ensureUsers(force = false): Observable<UserResponse[]> {
    return this.ensure(this._users, force, () =>
      this.userApi.list1(1, 1000).pipe(map(r => r.data || [])));
  }
  ensureTopics(force = false): Observable<TopicResponse[]> {
    return this.ensure(this._topics, force, () =>
      this.topicApi.list2(this.env.current(), 1, 1000).pipe(map(r => r.data || [])));
  }

  invalidateTeams(): void { this._teams.set(empty()); }
  invalidateUsers(): void { this._users.set(empty()); }
  invalidateTopics(): void { this._topics.set(empty()); }

  private ensure<T>(sig: any, force: boolean, loader: () => Observable<T[]>): Observable<T[]> {
    const cur = sig();
    if (!force && cur.loadedAt && Date.now() - cur.loadedAt < this.TTL) return of(cur.data);
    sig.set({ ...cur, loading: true });
    return loader().pipe(tap(data => sig.set({ data, loadedAt: Date.now(), loading: false })));
  }
}
'@

# ============================================================
Write-Section "EP-001: Process Definition"
# ============================================================
New-FileWithContent "src/app/features/process-definition/data-access/process-definition.facade.ts" @'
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
    return this.api.list7(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.teamId, f.search, f.tags, f.sortBy, f.sortDir);
  }

  // US-003: detail (+ optional bpmn xml + versions)
  getById(id: string, opts: { includeBpmn?: boolean; includeVersions?: boolean } = {}) {
    return this.api.getById4(this.e(), id, opts.includeBpmn, opts.includeVersions);
  }

  // US-009: validate BPMN (dry-run)
  validate(file: Blob) { return this.api.validate(this.e(), file); }

  // US-001, US-004: deploy new BPMN / new version
  deploy(file: Blob, request?: DeployProcessDefinitionRequest) {
    return this.api.deploy(this.e(), file, request);
  }

  // US-005: suspend
  suspend(id: string, request?: SuspendProcessDefinitionRequest) {
    return this.api.suspend1(this.e(), id, request);
  }

  // US-005: activate
  activate(id: string) { return this.api.activate(this.e(), id); }

  // US-007: archive (soft delete)
  archive(id: string, request: ArchiveProcessDefinitionRequest) {
    return this.api.archive(this.e(), id, request);
  }

  // US-008: change owner team
  changeOwner(id: string, request: ChangeOwnerRequest) {
    return this.api.changeOwner(this.e(), id, request);
  }

  // US-006: diff two versions
  diffVersions(id: string, fromVersion: number, toVersion: number) {
    return this.api.diffVersions(this.e(), id, fromVersion, toVersion);
  }

  // US-010: migrate running instances (returns BackgroundJob)
  migrateInstances(id: string, request: MigrateProcessDefinitionRequest) {
    return this.api.migrate(this.e(), id, request);
  }

  // US-012: update metadata (description, tags)
  updateMetadata(id: string, request: UpdateMetadataRequest) {
    return this.api.updateMetadata(this.e(), id, request);
  }

  // TODO backend: GET /process-definitions/{id}/topics
  //   list topics referenced by this BPMN (impact analysis, Model A bidirectional)
  // listReferencedTopics(id: string) {}
}
'@

# ============================================================
Write-Section "EP-002: Process Instance"
# ============================================================
New-FileWithContent "src/app/features/process-instance/data-access/process-instance.facade.ts" @'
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
'@

# ============================================================
Write-Section "EP-003: Job + Incident + Topic"
# ============================================================
New-FileWithContent "src/app/features/task/data-access/job.facade.ts" @'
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
    return this.api.list9(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.topicId, f.topicName, f.processDefinitionId, f.processInstanceId,
      f.lockedByServiceId, f.createdAfter, f.createdBefore, f.sortBy, f.sortDir);
  }

  // TODO backend: GET /jobs/{id} - detail with variables, stack trace, retry history
  // getById(id: string) {}
}
'@

New-FileWithContent "src/app/features/incident/data-access/incident.facade.ts" @'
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
    return this.api.list10(this.e(), f.page ?? 1, f.pageSize ?? 20,
      f.status, f.processDefinitionId, f.topicId, f.incidentType,
      f.createdAfter, f.createdBefore, f.sortBy, f.sortDir);
  }

  // US-026: detail (root cause, comments, related job)
  getById(id: string) { return this.api.getById5(this.e(), id); }

  // US-027: retry single
  retry(id: string, request?: RetryIncidentRequest) {
    return this.api.retry(this.e(), id, request);
  }

  // US-028: bulk retry (sync if <=100, async job if >100)
  bulkRetry(request: BulkRetryIncidentRequest) {
    return this.api.bulkRetry(this.e(), request);
  }

  // US-029: resolve manually (platform-only, no Zeebe call)
  resolve(id: string, request: ResolveIncidentRequest) {
    return this.api.resolve(this.e(), id, request);
  }

  // TODO backend: POST /incidents/{id}/comments - add comment (US-026 mentions comment history)
  // addComment(id: string, comment: string) {}
}
'@

New-FileWithContent "src/app/features/topic/data-access/topic.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { TopicService, UpdateTopicConfigRequest } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";
import { SharedCacheService } from "../../../core/cache/shared-cache.service";

@Injectable({ providedIn: "root" })
export class TopicFacade {
  private readonly api = inject(TopicService);
  private readonly env = inject(EnvContextService);
  private readonly cache = inject(SharedCacheService);
  private e() { return this.env.current(); }

  // Auto-discovered topics list. Model A: badge "Unclaimed" if ownerTeamName is null.
  list(page = 1, pageSize = 20, search?: string, ownerTeamId?: string) {
    return this.api.list2(this.e(), page, pageSize, search, ownerTeamId);
  }

  // US-030: config retry + timeout (only owner team + platform admin)
  updateConfig(id: string, request: UpdateTopicConfigRequest) {
    return this.api.updateConfig(this.e(), id, request);
  }

  invalidateCache() { this.cache.invalidateTopics(); }

  // === MODEL A: topic ownership (all TODO backend) ===
  // TODO backend: GET /topics/{id} - topic detail (config, stats, refs)
  // TODO backend: POST /topics/{id}/claim { teamId } - team claims unclaimed topic
  // TODO backend: POST /topics/{id}/transfer { toTeamId } - transfer ownership
  // TODO backend: GET /topics/{id}/services - services granted (bidirectional)
  // TODO backend: GET /topics/{id}/referenced-by - BPMN that reference (bidirectional)
  // TODO backend: GET /topics/{id}/stats - throughput, error rate
}
'@

# ============================================================
Write-Section "EP-004: Service"
# ============================================================
New-FileWithContent "src/app/features/service/data-access/service.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import {
  IntegrationService,
  IssueCredentialRequest, RegisterServiceRequest,
  UpdateServiceRequest, UpdateTopicPermissionsRequest
} from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class ServiceFacade {
  private readonly api = inject(IntegrationService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-034: list services + connection status
  list(page = 1, pageSize = 20, status?: string, ownerTeamId?: string) {
    return this.api.list5(this.e(), page, pageSize, status, ownerTeamId);
  }

  // US-034, US-035: detail + permitted topics + stats
  getById(id: string, statsFrom?: string, statsTo?: string) {
    return this.api.getById2(this.e(), id, statsFrom, statsTo);
  }

  // US-031: register new service
  register(request: RegisterServiceRequest) {
    return this.api.register(this.e(), request);
  }

  // US-036: update service (comm mode, rate limits, kafka topics)
  update(id: string, request: UpdateServiceRequest) {
    return this.api.update3(this.e(), id, request);
  }

  // US-032: issue new credential (secret shown ONCE)
  issueCredential(id: string, request: IssueCredentialRequest) {
    return this.api.issueCredential(this.e(), id, request);
  }

  // US-033: update permitted topics (multi-select)
  updateTopicPermissions(id: string, request: UpdateTopicPermissionsRequest) {
    return this.api.updateTopicPermissions(this.e(), id, request);
  }

  // US-035: active health check probe
  healthCheck(id: string) { return this.api.healthCheck(this.e(), id); }

  // TODO backend: DELETE /services/{id}/credentials/{credId} - revoke credential (US-032)
  // TODO backend: DELETE /services/{id} - unregister service
  // TODO backend: POST /services/{id}/suspend + /activate - pause dispatch to service
}
'@

# ============================================================
Write-Section "EP-005: System Config + Logs + Environment"
# ============================================================
New-FileWithContent "src/app/features/system/system-settings/data-access/system-config.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import {
  SystemConfigService, ExportConfigRequest, RestoreConfigRequest, UpdateSystemConfigRequest
} from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class SystemConfigFacade {
  private readonly api = inject(SystemConfigService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-041/42/43: update config (test connection then save)
  update(request: UpdateSystemConfigRequest) {
    return this.api.update2(this.e(), request);
  }

  // US-045: export backup (with/without secrets)
  export(request?: ExportConfigRequest) {
    return this.api._export(this.e(), request);
  }

  // US-046: restore from backup (dry-run supported)
  restore(request: RestoreConfigRequest) {
    return this.api.restore(this.e(), request);
  }

  // TODO backend: GET /system/configs?group=X - read current config (masked secrets)
  // TODO backend: POST /system/configs/test-connection - independent test button
}
'@

New-FileWithContent "src/app/features/system/system-logs/data-access/system-log.facade.ts" @'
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
    return this.api.list4(this.env.current(), f.page ?? 1, f.pageSize ?? 50,
      f.level, f.module, f.search, f.from, f.to);
  }

  // TODO backend: WebSocket/SSE endpoint for live tail
}
'@

New-FileWithContent "src/app/features/system/environment/data-access/environment.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { EnvironmentService, CreateEnvironmentRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class EnvironmentFacade {
  private readonly api = inject(EnvironmentService);
  private readonly ctx = inject(EnvContextService);

  // BR-030: list environments
  list() { return this.api.list11(); }

  // BR-030: create new env
  create(request: CreateEnvironmentRequest) { return this.api.create4(request); }

  // client-side: switch active env (persist to localStorage)
  switchEnvironment(env: string) { this.ctx.set(env); }
  currentEnv() { return this.ctx.current(); }

  // TODO backend: PUT /environments/{id} - update displayName/description
  // TODO backend: DELETE /environments/{id} - delete (guard: block production)
}
'@

# ============================================================
Write-Section "EP-006: User + Audit"
# ============================================================
New-FileWithContent "src/app/features/user/user/data-access/user.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import {
  UserService,
  CreateUserRequest, UpdateRolesRequest, UpdateTeamScopesRequest, UpdateUserRequest
} from "../../../../core/api";

export interface UserFilter {
  page?: number; pageSize?: number; search?: string; teamId?: string;
}

@Injectable({ providedIn: "root" })
export class UserFacade {
  private readonly api = inject(UserService);

  // US-048: list users
  list(f: UserFilter = {}) {
    return this.api.list1(f.page ?? 1, f.pageSize ?? 20, f.search, f.teamId);
  }

  // US-048: user detail
  getById(id: string) { return this.api.getById(id); }

  // US-048: create user
  create(request: CreateUserRequest) { return this.api.create1(request); }

  // US-048: update profile
  update(id: string, request: UpdateUserRequest) { return this.api.update(id, request); }

  // US-048: disable = update with disabled=true
  disable(id: string) { return this.api.update(id, { disabled: true }); }
  enable(id: string) { return this.api.update(id, { disabled: false }); }

  // US-048: soft delete
  delete(id: string) { return this.api.delete1(id); }

  // US-049: RBAC roles
  updateRoles(id: string, roles: string[]) {
    return this.api.updateRoles(id, { roles } as UpdateRolesRequest);
  }

  // US-050: team scopes
  updateTeamScopes(id: string, teamIds: string[]) {
    return this.api.updateTeamScopes(id, { teamIds } as UpdateTeamScopesRequest);
  }

  // TODO backend: GET /users/me - current profile (avoid JWT decode hack)
  // TODO backend: POST /users/me/change-password
  // TODO backend: POST /users/{id}/reset-password (admin)
}
'@

New-FileWithContent "src/app/features/audit/data-access/audit-log.facade.ts" @'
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
    return this.api.list12(this.env.current(), f.page ?? 1, f.pageSize ?? 20,
      f.actorUserId, f.action, f.resourceType, f.createdAfter, f.createdBefore);
  }

  // TODO backend: POST /reports/export with scope=audit - export CSV for compliance
}
'@

# ============================================================
Write-Section "EP-007: Dashboard + Alerting + Report"
# ============================================================
New-FileWithContent "src/app/features/dashboard/data-access/dashboard.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { DashboardService } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class DashboardFacade {
  private readonly api = inject(DashboardService);
  private readonly env = inject(EnvContextService);

  // US-053, BR-025: overview (running, incidents, throughput, top failing, sync lag)
  overview() { return this.api.overview(this.env.current()); }
}
'@

New-FileWithContent "src/app/features/system/alerting-settings/data-access/alert-rule.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { AlertRuleService, CreateAlertRuleRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class AlertRuleFacade {
  private readonly api = inject(AlertRuleService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-056: list alert rules
  list(page = 1, pageSize = 20) { return this.api.list13(this.e(), page, pageSize); }

  // US-056: create rule
  create(request: CreateAlertRuleRequest) { return this.api.create5(this.e(), request); }

  // US-056: update rule (or toggle enabled)
  update(id: string, request: CreateAlertRuleRequest) {
    return this.api.update4(this.e(), id, request);
  }

  // US-056: delete rule
  delete(id: string) { return this.api.delete3(this.e(), id); }

  // TODO backend: GET /alert-rules/{id}/notifications - fired alert history
}
'@

New-FileWithContent "src/app/features/system/alerting-settings/data-access/notification-channel.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { NotificationChannelService, CreateNotificationChannelRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class NotificationChannelFacade {
  private readonly api = inject(NotificationChannelService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-057: list channels (email, slack, webhook)
  list(page = 1, pageSize = 20) { return this.api.list8(this.e(), page, pageSize); }

  // US-057: create channel
  create(request: CreateNotificationChannelRequest) {
    return this.api.create3(this.e(), request);
  }

  // US-057: send test notification
  test(id: string) { return this.api.test(this.e(), id); }

  // TODO backend: PUT /notification-channels/{id} - update
  // TODO backend: DELETE /notification-channels/{id} - remove
}
'@

New-FileWithContent "src/app/features/report/data-access/report.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { ReportService, ExportReportRequest } from "../../../core/api";
import { EnvContextService } from "../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class ReportFacade {
  private readonly api = inject(ReportService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-054: process performance trend
  processPerformance(processDefinitionId?: string, from?: string, to?: string) {
    return this.api.processPerformance(this.e(), processDefinitionId, from, to);
  }

  // US-055: service performance comparison
  servicePerformance(from?: string, to?: string) {
    return this.api.servicePerformance(this.e(), from, to);
  }

  // US-058: export report (background job if >10k rows)
  export(request: ExportReportRequest) { return this.api.export1(this.e(), request); }

  // TODO backend: URL to download the finished report file
}
'@

# ============================================================
Write-Section "EP-009: Webhook"
# ============================================================
New-FileWithContent "src/app/features/system/webhook-list/data-access/webhook.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { WebhookService, CreateWebhookRequest } from "../../../../core/api";
import { EnvContextService } from "../../../../core/context/env-context.service";

@Injectable({ providedIn: "root" })
export class WebhookFacade {
  private readonly api = inject(WebhookService);
  private readonly env = inject(EnvContextService);
  private e() { return this.env.current(); }

  // US-068: list subscriptions
  list(page = 1, pageSize = 20) { return this.api.list(this.e(), page, pageSize); }

  // US-068: register webhook
  create(request: CreateWebhookRequest) { return this.api.create(this.e(), request); }

  // US-068: unsubscribe
  delete(id: string) { return this.api._delete(this.e(), id); }

  // TODO backend: PUT /webhooks/{id} - update URL/events
  // TODO backend: POST /webhooks/{id}/regenerate-secret - rotate HMAC secret
  // TODO backend: GET /webhooks/{id}/delivery-logs - debug delivery history
  // TODO backend: POST /webhooks/{id}/test - send test event
  // TODO backend: GET /webhooks/event-types - enum of subscribable events
}
'@

# ============================================================
Write-Section "Utility: Background Job + Auth"
# ============================================================
New-FileWithContent "src/app/features/background-job/data-access/background-job.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { BackgroundJobService } from "../../../core/api";

@Injectable({ providedIn: "root" })
export class BackgroundJobFacade {
  private readonly api = inject(BackgroundJobService);

  // poll async job status (migrate, bulk retry, export...)
  getById(id: string) { return this.api.getById6(id); }

  // TODO backend: GET /background-jobs?status=running - list all running jobs (admin)
  // TODO backend: POST /background-jobs/{id}/cancel - cancel a running job
}
'@

New-FileWithContent "src/app/features/auth/data-access/auth.facade.ts" @'
import { Injectable, inject } from "@angular/core";
import { AuthService, LoginRequest, SsoConfigRequest } from "../../../core/api";

@Injectable({ providedIn: "root" })
export class AuthFacade {
  private readonly api = inject(AuthService);

  // Auth
  login(request: LoginRequest) { return this.api.login(request); }

  // US-052: configure SSO provider
  configureSso(request: SsoConfigRequest) { return this.api.configureSso(request); }

  // US-052: test SSO connectivity before activating
  testSsoConnection(request: SsoConfigRequest) { return this.api.testSsoConnection(request); }

  // TODO backend: GET /users/me - profile (currently decoding JWT locally - not optimal)
  // TODO backend: POST /auth/refresh - refresh JWT token
  // TODO backend: GET /auth/sso/authorize + /callback - SSO redirect flow
}
'@

# ============================================================
Write-Section "TODO backend documentation"
# ============================================================
New-FileWithContent "docs/todo-backend.md" @'
# TODO Backend - Endpoints thieu

## P0 (block core features)

| Endpoint | Feature | Purpose |
|---|---|---|
| GET /users/me | Auth | Profile hien tai (thay cho decode JWT client-side) |
| GET /topics/{id} | Topic | Chi tiet topic (config, stats, refs) |
| POST /topics/{id}/claim | Topic (Model A) | Team claim topic unclaimed |
| POST /topics/{id}/transfer | Topic (Model A) | Chuyen owner topic sang team khac |

## P1 (bidirectional visibility + core UX)

| Endpoint | Feature | Purpose |
|---|---|---|
| GET /topics/{id}/referenced-by | Topic | BPMN nao dang goi topic (impact analysis) |
| GET /topics/{id}/services | Topic | Service nao dang subscribe topic |
| GET /process-definitions/{id}/topics | ProcessDef | Topic ma BPMN reference |
| POST /incidents/{id}/comments | Incident | Comment tren incident |
| DELETE /services/{id}/credentials/{credId} | Service | Revoke credential (US-032) |
| PUT /webhooks/{id} | Webhook | Update URL / event types |
| GET /webhooks/{id}/delivery-logs | Webhook | Debug delivery |
| PUT /notification-channels/{id} | Alerting | Update channel |
| DELETE /notification-channels/{id} | Alerting | Delete channel |

## P2 (nice-to-have)

| Endpoint | Feature | Purpose |
|---|---|---|
| POST /teams/{fromId}/transfer/{toId} | Team | Bulk transfer resource khi delete team |
| GET /teams/{id}/ownership-summary | Team | Badge counter (processCount, serviceCount, topicCount) |
| GET /system/configs | System | Doc config hien tai (masked secrets) |
| POST /system/configs/test-connection | System | Test connect doc lap (khong save) |
| POST /auth/refresh | Auth | Refresh JWT |
| POST /users/me/change-password | User | User doi mat khau |
| POST /users/{id}/reset-password | User | Admin reset mat khau |
| DELETE /services/{id} | Service | Xoa service |
| POST /services/{id}/suspend + /activate | Service | Tam ngung dispatch |
| GET /jobs/{id} | Job | Chi tiet job voi variables + stack |
| PUT /environments/{id} | Env | Sua env |
| DELETE /environments/{id} | Env | Xoa env (guard production) |

## P3 (advanced)

| Endpoint | Feature | Purpose |
|---|---|---|
| GET /alert-rules/{id}/notifications | Alerting | Lich su alert da fire |
| POST /webhooks/{id}/test | Webhook | Gui test event |
| POST /webhooks/{id}/regenerate-secret | Webhook | Xoay HMAC secret |
| GET /webhooks/event-types | Webhook | Enum event types |
| POST /process-instances/bulk-terminate | Ops | Terminate nhieu instance |
| GET /background-jobs?status=running | Admin | List background jobs |
| POST /background-jobs/{id}/cancel | Admin | Huy background job |
| GET /topics/{id}/stats | Topic | Throughput, error rate per topic |

## Nguyen tac dat ten

- REST verb + resource: `POST /topics/{id}/claim` (khong dung `/claim-topic`)
- Query filter dung param, khong dung path: `?ownerTeamId=X`
- Bidirectional visibility endpoints: `/{X}/referenced-by`, `/{X}/services`
'@

# ============================================================
Write-Section "Cleanup: remove obsolete NgRx stores (moved to Facade)"
# ============================================================

# Note: cac feature co store cu (service-list, service-detail, process-definition-list, ...) 
# van giu tam thoi de khong pha UI hien tai. Se cleanup dan trong tung phase sau.
Write-Host "  (Old NgRx stores kept temporarily - will refactor per phase)" -ForegroundColor Gray

Write-Host ""
Write-Host "===================================================" -ForegroundColor Green
Write-Host " Actions foundation setup complete!" -ForegroundColor Green
Write-Host "===================================================" -ForegroundColor Green
Write-Host ""
Write-Host " Created facades for:" -ForegroundColor Yellow
Write-Host "  - ProcessDefinition, ProcessInstance" -ForegroundColor White
Write-Host "  - Job, Incident, Topic" -ForegroundColor White
Write-Host "  - Service (Integration)" -ForegroundColor White
Write-Host "  - User, AuditLog" -ForegroundColor White
Write-Host "  - Dashboard, AlertRule, NotificationChannel, Report" -ForegroundColor White
Write-Host "  - SystemConfig, SystemLog, Environment" -ForegroundColor White
Write-Host "  - Webhook, BackgroundJob, Auth" -ForegroundColor White
Write-Host ""
Write-Host " TODO backend documented at: docs/todo-backend.md" -ForegroundColor Yellow
Write-Host ""
Write-Host " Next: pick a phase to build UI on top of these facades" -ForegroundColor Cyan
Write-Host "   Phase 2: User + Env switcher on topbar" -ForegroundColor White
Write-Host "   Phase 3: Service (using team-picker)" -ForegroundColor White
Write-Host "   Phase 4: Topic (needs backend P0 endpoints)" -ForegroundColor White
Write-Host ""