# ==========================================================
# generate-missing-frontend-features.ps1
# Tạo các file còn thiếu cho frontend Angular/NgRx
# Sử dụng service từ core/api đã được generate
# Chạy từ thư mục gốc của frontend (workflow-platform-ui)
# ==========================================================

$ErrorActionPreference = "Stop"
$root = Get-Location

function New-File {
  param([string]$RelPath, [string]$Content)
  $full = Join-Path $root $RelPath
  $dir = Split-Path $full -Parent
  New-Item -ItemType Directory -Force -Path $dir | Out-Null
  Set-Content -Path $full -Value $Content -Encoding UTF8
  Write-Host "Created: $RelPath"
}

$BASE = "src/app/features"

# ==========================================================
# 1. FEATURE: Task
# ==========================================================

# task-list.action.ts
New-File "$BASE/task/task-list/store/task-list.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseJobResponse } from "../../../../core/api";

export interface TaskListFilter {
  page?: number;
  pageSize?: number;
  status?: string[];
  topicId?: string;
  processDefinitionId?: string;
  processInstanceId?: string;
  sortBy?: string;
  sortDir?: string;
}

export const TaskListActions = createActionGroup({
  source: "TaskList",
  events: {
    "Load List": props<{ filter: TaskListFilter }>(),
    "Load List Success": props<{ response: PageResponseJobResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# task-list.effect.ts
New-File "$BASE/task/task-list/store/task-list.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { TaskListActions } from "./task-list.action";
import { JobService } from "../../../../core/api";

@Injectable()
export class TaskListEffects {
  constructor(
    private actions$: Actions,
    private jobService: JobService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TaskListActions.loadList),
      switchMap(({ filter }) =>
        this.jobService.list9(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.status || ["pending", "locked"],
          filter.topicId,
          undefined,
          undefined,
          filter.processDefinitionId,
          filter.processInstanceId,
          undefined,
          undefined,
          undefined,
          undefined,
          undefined,
          undefined
        ).pipe(
          map((response) => TaskListActions.loadListSuccess({ response })),
          catchError((error) => of(TaskListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# task-list.reducer.ts
New-File "$BASE/task/task-list/store/task-list.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { TaskListState, initialTaskListState } from "../types/task-list.state";
import { TaskListActions } from "./task-list.action";

export const taskListReducer = createReducer(
  initialTaskListState,
  on(TaskListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(TaskListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(TaskListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(TaskListActions.reset, () => ({
    ...initialTaskListState,
  })),
);
'@

# task-list.interface.ts
New-File "$BASE/task/task-list/types/task-list.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho task-list tại đây
// Sử dụng các model từ core/api đã được generate
'@

# task-list.state.ts
New-File "$BASE/task/task-list/types/task-list.state.ts" @'
import { JobResponse, Pagination } from "../../../../core/api";

export interface TaskListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: JobResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialTaskListState: TaskListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
'@

# ==========================================================
# 2. FEATURE: Audit Log
# ==========================================================

# audit-log-list.action.ts
New-File "$BASE/audit/audit-log-list/store/audit-log-list.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseAuditLogResponse } from "../../../../core/api";

export interface AuditLogFilter {
  page?: number;
  pageSize?: number;
  actorUserId?: string;
  action?: string;
  resourceType?: string;
  createdAfter?: string;
  createdBefore?: string;
}

export const AuditLogListActions = createActionGroup({
  source: "AuditLogList",
  events: {
    "Load List": props<{ filter: AuditLogFilter }>(),
    "Load List Success": props<{ response: PageResponseAuditLogResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# audit-log-list.effect.ts
New-File "$BASE/audit/audit-log-list/store/audit-log-list.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AuditLogListActions } from "./audit-log-list.action";
import { AuditLogService } from "../../../../core/api";

@Injectable()
export class AuditLogListEffects {
  constructor(
    private actions$: Actions,
    private auditLogService: AuditLogService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuditLogListActions.loadList),
      switchMap(({ filter }) =>
        this.auditLogService.list12(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.actorUserId,
          filter.action,
          filter.resourceType,
          filter.createdAfter,
          filter.createdBefore
        ).pipe(
          map((response) => AuditLogListActions.loadListSuccess({ response })),
          catchError((error) => of(AuditLogListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# audit-log-list.reducer.ts
New-File "$BASE/audit/audit-log-list/store/audit-log-list.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { AuditLogListState, initialAuditLogListState } from "../types/audit-log-list.state";
import { AuditLogListActions } from "./audit-log-list.action";

export const auditLogListReducer = createReducer(
  initialAuditLogListState,
  on(AuditLogListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(AuditLogListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(AuditLogListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(AuditLogListActions.reset, () => ({
    ...initialAuditLogListState,
  })),
);
'@

# audit-log-list.interface.ts
New-File "$BASE/audit/audit-log-list/types/audit-log-list.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho audit-log-list tại đây
'@

# audit-log-list.state.ts
New-File "$BASE/audit/audit-log-list/types/audit-log-list.state.ts" @'
import { AuditLogResponse, Pagination } from "../../../../core/api";

export interface AuditLogListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: AuditLogResponse[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialAuditLogListState: AuditLogListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
'@

# Sửa audit.routes.ts
New-File "$BASE/audit/audit.routes.ts" @'
import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./audit-log-list/audit-log-list").then(m => m.AuditLogList)
  }
];
'@

# ==========================================================
# 3. FEATURE: System Settings
# ==========================================================

# system-settings.action.ts
New-File "$BASE/system/system-settings/store/system-settings.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { SystemConfigResponse, UpdateSystemConfigRequest } from "../../../../core/api";

export const SystemSettingsActions = createActionGroup({
  source: "SystemSettings",
  events: {
    "Update Config": props<{ request: UpdateSystemConfigRequest }>(),
    "Update Config Success": props<{ response: SystemConfigResponse }>(),
    "Update Config Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# system-settings.effect.ts
New-File "$BASE/system/system-settings/store/system-settings.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { SystemSettingsActions } from "./system-settings.action";
import { SystemConfigService } from "../../../../core/api";

@Injectable()
export class SystemSettingsEffects {
  constructor(
    private actions$: Actions,
    private systemConfigService: SystemConfigService,
  ) {}

  updateConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SystemSettingsActions.updateConfig),
      switchMap(({ request }) =>
        this.systemConfigService.update2("dev", request).pipe(
          map((response) => SystemSettingsActions.updateConfigSuccess({ response: response.data! })),
          catchError((error) => of(SystemSettingsActions.updateConfigFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# system-settings.reducer.ts
New-File "$BASE/system/system-settings/store/system-settings.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { SystemSettingsState, initialSystemSettingsState } from "../types/system-settings.state";
import { SystemSettingsActions } from "./system-settings.action";

export const systemSettingsReducer = createReducer(
  initialSystemSettingsState,
  on(SystemSettingsActions.updateConfig, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(SystemSettingsActions.updateConfigSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    config: response,
  })),
  on(SystemSettingsActions.updateConfigFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(SystemSettingsActions.reset, () => ({
    ...initialSystemSettingsState,
  })),
);
'@

# system-settings.interface.ts
New-File "$BASE/system/system-settings/types/system-settings.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho system-settings tại đây
'@

# system-settings.state.ts
New-File "$BASE/system/system-settings/types/system-settings.state.ts" @'
import { SystemConfigResponse } from "../../../../core/api";

export interface SystemSettingsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  config: SystemConfigResponse | null;
  error: any | null;
}

export const initialSystemSettingsState: SystemSettingsState = {
  status: "idle",
  config: null,
  error: null,
};
'@

# ==========================================================
# 4. FEATURE: Auth Settings
# ==========================================================

# auth-settings.action.ts
New-File "$BASE/system/auth-settings/store/auth-settings.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { SsoConfigRequest, SsoTestConnectionResponse } from "../../../../core/api";

export const AuthSettingsActions = createActionGroup({
  source: "AuthSettings",
  events: {
    "Configure SSO": props<{ request: SsoConfigRequest }>(),
    "Configure SSO Success": props<{ response: any }>(),
    "Configure SSO Failure": props<{ error: any }>(),
    "Test Connection": props<{ request: SsoConfigRequest }>(),
    "Test Connection Success": props<{ response: SsoTestConnectionResponse }>(),
    "Test Connection Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# auth-settings.effect.ts
New-File "$BASE/system/auth-settings/store/auth-settings.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AuthSettingsActions } from "./auth-settings.action";
import { AuthService } from "../../../../core/api";

@Injectable()
export class AuthSettingsEffects {
  constructor(
    private actions$: Actions,
    private authService: AuthService,
  ) {}

  configureSso$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthSettingsActions.configureSSO),
      switchMap(({ request }) =>
        this.authService.configureSso(request).pipe(
          map((response) => AuthSettingsActions.configureSSOSuccess({ response: response.data! })),
          catchError((error) => of(AuthSettingsActions.configureSSOFailure({ error }))),
        ),
      ),
    ),
  );

  testConnection$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthSettingsActions.testConnection),
      switchMap(({ request }) =>
        this.authService.testSsoConnection(request).pipe(
          map((response) => AuthSettingsActions.testConnectionSuccess({ response: response.data! })),
          catchError((error) => of(AuthSettingsActions.testConnectionFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# auth-settings.reducer.ts
New-File "$BASE/system/auth-settings/store/auth-settings.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { AuthSettingsState, initialAuthSettingsState } from "../types/auth-settings.state";
import { AuthSettingsActions } from "./auth-settings.action";

export const authSettingsReducer = createReducer(
  initialAuthSettingsState,
  on(AuthSettingsActions.configureSSO, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(AuthSettingsActions.configureSSOSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    configResult: response,
  })),
  on(AuthSettingsActions.configureSSOFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(AuthSettingsActions.testConnection, (state) => ({
    ...state,
    testStatus: "loading",
    testError: null,
  })),
  on(AuthSettingsActions.testConnectionSuccess, (state, { response }) => ({
    ...state,
    testStatus: "succeeded",
    testResult: response,
  })),
  on(AuthSettingsActions.testConnectionFailure, (state, { error }) => ({
    ...state,
    testStatus: "failed",
    testError: error,
  })),
  on(AuthSettingsActions.reset, () => ({
    ...initialAuthSettingsState,
  })),
);
'@

# auth-settings.interface.ts
New-File "$BASE/system/auth-settings/types/auth-settings.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho auth-settings tại đây
'@

# auth-settings.state.ts
New-File "$BASE/system/auth-settings/types/auth-settings.state.ts" @'
import { SsoTestConnectionResponse } from "../../../../core/api";

export interface AuthSettingsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  configResult: any | null;
  error: any | null;
  testStatus: "idle" | "loading" | "succeeded" | "failed";
  testResult: SsoTestConnectionResponse | null;
  testError: any | null;
}

export const initialAuthSettingsState: AuthSettingsState = {
  status: "idle",
  configResult: null,
  error: null,
  testStatus: "idle",
  testResult: null,
  testError: null,
};
'@

# ==========================================================
# 5. FEATURE: Alerting Settings
# ==========================================================

# alerting-settings.action.ts
New-File "$BASE/system/alerting-settings/store/alerting-settings.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  AlertRuleResponse,
  CreateAlertRuleRequest,
  CreateNotificationChannelRequest,
  NotificationChannelResponse,
  PageResponseAlertRuleResponse,
  PageResponseNotificationChannelResponse
} from "../../../../core/api";

export const AlertingSettingsActions = createActionGroup({
  source: "AlertingSettings",
  events: {
    // Alert Rules
    "Load Alert Rules": emptyProps(),
    "Load Alert Rules Success": props<{ response: PageResponseAlertRuleResponse }>(),
    "Load Alert Rules Failure": props<{ error: any }>(),
    "Create Alert Rule": props<{ request: CreateAlertRuleRequest }>(),
    "Create Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Create Alert Rule Failure": props<{ error: any }>(),
    "Update Alert Rule": props<{ id: string; request: CreateAlertRuleRequest }>(),
    "Update Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Update Alert Rule Failure": props<{ error: any }>(),
    "Delete Alert Rule": props<{ id: string }>(),
    "Delete Alert Rule Success": props<{ id: string }>(),
    "Delete Alert Rule Failure": props<{ error: any }>(),

    // Notification Channels
    "Load Notification Channels": emptyProps(),
    "Load Notification Channels Success": props<{ response: PageResponseNotificationChannelResponse }>(),
    "Load Notification Channels Failure": props<{ error: any }>(),
    "Create Notification Channel": props<{ request: CreateNotificationChannelRequest }>(),
    "Create Notification Channel Success": props<{ response: NotificationChannelResponse }>(),
    "Create Notification Channel Failure": props<{ error: any }>(),
    "Test Notification Channel": props<{ id: string }>(),
    "Test Notification Channel Success": props<{ response: any }>(),
    "Test Notification Channel Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# alerting-settings.effect.ts
New-File "$BASE/system/alerting-settings/store/alerting-settings.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AlertingSettingsActions } from "./alerting-settings.action";
import { AlertRuleService, NotificationChannelService } from "../../../../core/api";

@Injectable()
export class AlertingSettingsEffects {
  constructor(
    private actions$: Actions,
    private alertRuleService: AlertRuleService,
    private notificationChannelService: NotificationChannelService,
  ) {}

  // Alert Rules
  loadAlertRules$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.loadAlertRules),
      switchMap(() =>
        this.alertRuleService.list13("dev").pipe(
          map((response) => AlertingSettingsActions.loadAlertRulesSuccess({ response })),
          catchError((error) => of(AlertingSettingsActions.loadAlertRulesFailure({ error }))),
        ),
      ),
    ),
  );

  createAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createAlertRule),
      switchMap(({ request }) =>
        this.alertRuleService.create5("dev", request).pipe(
          map((response) => AlertingSettingsActions.createAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  updateAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.updateAlertRule),
      switchMap(({ id, request }) =>
        this.alertRuleService.update4("dev", request).pipe(
          map((response) => AlertingSettingsActions.updateAlertRuleSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.updateAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  deleteAlertRule$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.deleteAlertRule),
      switchMap(({ id }) =>
        this.alertRuleService.delete3("dev").pipe(
          map(() => AlertingSettingsActions.deleteAlertRuleSuccess({ id })),
          catchError((error) => of(AlertingSettingsActions.deleteAlertRuleFailure({ error }))),
        ),
      ),
    ),
  );

  // Notification Channels
  loadNotificationChannels$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.loadNotificationChannels),
      switchMap(() =>
        this.notificationChannelService.list8("dev").pipe(
          map((response) => AlertingSettingsActions.loadNotificationChannelsSuccess({ response })),
          catchError((error) => of(AlertingSettingsActions.loadNotificationChannelsFailure({ error }))),
        ),
      ),
    ),
  );

  createNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.createNotificationChannel),
      switchMap(({ request }) =>
        this.notificationChannelService.create3("dev", request).pipe(
          map((response) => AlertingSettingsActions.createNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.createNotificationChannelFailure({ error }))),
        ),
      ),
    ),
  );

  testNotificationChannel$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AlertingSettingsActions.testNotificationChannel),
      switchMap(({ id }) =>
        this.notificationChannelService.test("dev").pipe(
          map((response) => AlertingSettingsActions.testNotificationChannelSuccess({ response: response.data! })),
          catchError((error) => of(AlertingSettingsActions.testNotificationChannelFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# alerting-settings.reducer.ts
New-File "$BASE/system/alerting-settings/store/alerting-settings.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { AlertingSettingsState, initialAlertingSettingsState } from "../types/alerting-settings.state";
import { AlertingSettingsActions } from "./alerting-settings.action";

export const alertingSettingsReducer = createReducer(
  initialAlertingSettingsState,
  // Alert Rules
  on(AlertingSettingsActions.loadAlertRules, (state) => ({
    ...state,
    alertRulesStatus: "loading",
    alertRulesError: null,
  })),
  on(AlertingSettingsActions.loadAlertRulesSuccess, (state, { response }) => ({
    ...state,
    alertRulesStatus: "succeeded",
    alertRules: response.data || [],
    alertRulesPagination: response.pagination || null,
  })),
  on(AlertingSettingsActions.loadAlertRulesFailure, (state, { error }) => ({
    ...state,
    alertRulesStatus: "failed",
    alertRulesError: error,
  })),
  on(AlertingSettingsActions.createAlertRuleSuccess, (state, { response }) => ({
    ...state,
    alertRules: [response, ...(state.alertRules || [])],
  })),
  on(AlertingSettingsActions.updateAlertRuleSuccess, (state, { response }) => ({
    ...state,
    alertRules: state.alertRules.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(AlertingSettingsActions.deleteAlertRuleSuccess, (state, { id }) => ({
    ...state,
    alertRules: state.alertRules.filter((item) => item.id !== id),
  })),

  // Notification Channels
  on(AlertingSettingsActions.loadNotificationChannels, (state) => ({
    ...state,
    channelsStatus: "loading",
    channelsError: null,
  })),
  on(AlertingSettingsActions.loadNotificationChannelsSuccess, (state, { response }) => ({
    ...state,
    channelsStatus: "succeeded",
    notificationChannels: response.data || [],
    channelsPagination: response.pagination || null,
  })),
  on(AlertingSettingsActions.loadNotificationChannelsFailure, (state, { error }) => ({
    ...state,
    channelsStatus: "failed",
    channelsError: error,
  })),
  on(AlertingSettingsActions.createNotificationChannelSuccess, (state, { response }) => ({
    ...state,
    notificationChannels: [response, ...(state.notificationChannels || [])],
  })),
  on(AlertingSettingsActions.testNotificationChannel, (state) => ({
    ...state,
    testStatus: "loading",
    testError: null,
  })),
  on(AlertingSettingsActions.testNotificationChannelSuccess, (state, { response }) => ({
    ...state,
    testStatus: "succeeded",
    testResult: response,
  })),
  on(AlertingSettingsActions.testNotificationChannelFailure, (state, { error }) => ({
    ...state,
    testStatus: "failed",
    testError: error,
  })),
  on(AlertingSettingsActions.reset, () => ({
    ...initialAlertingSettingsState,
  })),
);
'@

# alerting-settings.interface.ts
New-File "$BASE/system/alerting-settings/types/alerting-settings.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho alerting-settings tại đây
'@

# alerting-settings.state.ts
New-File "$BASE/system/alerting-settings/types/alerting-settings.state.ts" @'
import {
  AlertRuleResponse,
  NotificationChannelResponse,
  Pagination
} from "../../../../core/api";

export interface AlertingSettingsState {
  // Alert Rules
  alertRulesStatus: "idle" | "loading" | "succeeded" | "failed";
  alertRules: AlertRuleResponse[];
  alertRulesPagination: Pagination | null;
  alertRulesError: any | null;

  // Notification Channels
  channelsStatus: "idle" | "loading" | "succeeded" | "failed";
  notificationChannels: NotificationChannelResponse[];
  channelsPagination: Pagination | null;
  channelsError: any | null;

  // Test
  testStatus: "idle" | "loading" | "succeeded" | "failed";
  testResult: any | null;
  testError: any | null;
}

export const initialAlertingSettingsState: AlertingSettingsState = {
  alertRulesStatus: "idle",
  alertRules: [],
  alertRulesPagination: null,
  alertRulesError: null,
  channelsStatus: "idle",
  notificationChannels: [],
  channelsPagination: null,
  channelsError: null,
  testStatus: "idle",
  testResult: null,
  testError: null,
};
'@

# ==========================================================
# 6. FEATURE: Webhook List
# ==========================================================

# webhook-list.action.ts
New-File "$BASE/system/webhook-list/store/webhook-list.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  CreateWebhookRequest,
  PageResponseWebhookResponse,
  WebhookResponse
} from "../../../../core/api";

export interface WebhookFilter {
  page?: number;
  pageSize?: number;
}

export const WebhookListActions = createActionGroup({
  source: "WebhookList",
  events: {
    "Load List": props<{ filter: WebhookFilter }>(),
    "Load List Success": props<{ response: PageResponseWebhookResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Create": props<{ request: CreateWebhookRequest }>(),
    "Create Success": props<{ response: WebhookResponse }>(),
    "Create Failure": props<{ error: any }>(),
    "Delete": props<{ id: string }>(),
    "Delete Success": props<{ id: string }>(),
    "Delete Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# webhook-list.effect.ts
New-File "$BASE/system/webhook-list/store/webhook-list.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { WebhookListActions } from "./webhook-list.action";
import { WebhookService } from "../../../../core/api";

@Injectable()
export class WebhookListEffects {
  constructor(
    private actions$: Actions,
    private webhookService: WebhookService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.loadList),
      switchMap(({ filter }) =>
        this.webhookService.list("dev", filter.page || 1, filter.pageSize || 20).pipe(
          map((response) => WebhookListActions.loadListSuccess({ response })),
          catchError((error) => of(WebhookListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  create$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.create),
      switchMap(({ request }) =>
        this.webhookService.create("dev", request).pipe(
          map((response) => WebhookListActions.createSuccess({ response: response.data! })),
          catchError((error) => of(WebhookListActions.createFailure({ error }))),
        ),
      ),
    ),
  );

  delete$ = createEffect(() =>
    this.actions$.pipe(
      ofType(WebhookListActions.delete),
      switchMap(({ id }) =>
        this.webhookService._delete("dev").pipe(
          map(() => WebhookListActions.deleteSuccess({ id })),
          catchError((error) => of(WebhookListActions.deleteFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# webhook-list.reducer.ts
New-File "$BASE/system/webhook-list/store/webhook-list.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { WebhookListState, initialWebhookListState } from "../types/webhook-list.state";
import { WebhookListActions } from "./webhook-list.action";

export const webhookListReducer = createReducer(
  initialWebhookListState,
  on(WebhookListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(WebhookListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(WebhookListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(WebhookListActions.create, (state) => ({
    ...state,
    actionStatus: "loading",
    actionError: null,
  })),
  on(WebhookListActions.createSuccess, (state, { response }) => ({
    ...state,
    actionStatus: "succeeded",
    items: [response, ...state.items],
  })),
  on(WebhookListActions.createFailure, (state, { error }) => ({
    ...state,
    actionStatus: "failed",
    actionError: error,
  })),
  on(WebhookListActions.deleteSuccess, (state, { id }) => ({
    ...state,
    actionStatus: "succeeded",
    items: state.items.filter((item) => item.id !== id),
  })),
  on(WebhookListActions.reset, () => ({
    ...initialWebhookListState,
  })),
);
'@

# webhook-list.interface.ts
New-File "$BASE/system/webhook-list/types/webhook-list.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho webhook-list tại đây
'@

# webhook-list.state.ts
New-File "$BASE/system/webhook-list/types/webhook-list.state.ts" @'
import { WebhookResponse, Pagination } from "../../../../core/api";

export interface WebhookListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: WebhookResponse[];
  pagination: Pagination | null;
  error: any | null;
  actionStatus: "idle" | "loading" | "succeeded" | "failed";
  actionError: any | null;
}

export const initialWebhookListState: WebhookListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
  actionStatus: "idle",
  actionError: null,
};
'@

# ==========================================================
# 7. FEATURE: System Logs
# ==========================================================

# system-logs.action.ts
New-File "$BASE/system/system-logs/store/system-logs.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { PageResponseMapStringObject } from "../../../../core/api";

export interface SystemLogFilter {
  page?: number;
  pageSize?: number;
  level?: string;
  module?: string;
  search?: string;
  from?: string;
  to?: string;
}

export const SystemLogsActions = createActionGroup({
  source: "SystemLogs",
  events: {
    "Load List": props<{ filter: SystemLogFilter }>(),
    "Load List Success": props<{ response: PageResponseMapStringObject }>(),
    "Load List Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# system-logs.effect.ts
New-File "$BASE/system/system-logs/store/system-logs.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { SystemLogsActions } from "./system-logs.action";
import { SystemLogService } from "../../../../core/api";

@Injectable()
export class SystemLogsEffects {
  constructor(
    private actions$: Actions,
    private systemLogService: SystemLogService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SystemLogsActions.loadList),
      switchMap(({ filter }) =>
        this.systemLogService.list4(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.level,
          filter.module,
          filter.search,
          filter.from,
          filter.to
        ).pipe(
          map((response) => SystemLogsActions.loadListSuccess({ response })),
          catchError((error) => of(SystemLogsActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# system-logs.reducer.ts
New-File "$BASE/system/system-logs/store/system-logs.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { SystemLogsState, initialSystemLogsState } from "../types/system-logs.state";
import { SystemLogsActions } from "./system-logs.action";

export const systemLogsReducer = createReducer(
  initialSystemLogsState,
  on(SystemLogsActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(SystemLogsActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(SystemLogsActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(SystemLogsActions.reset, () => ({
    ...initialSystemLogsState,
  })),
);
'@

# system-logs.interface.ts
New-File "$BASE/system/system-logs/types/system-logs.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho system-logs tại đây
'@

# system-logs.state.ts
New-File "$BASE/system/system-logs/types/system-logs.state.ts" @'
import { Pagination } from "../../../../core/api";

export interface SystemLogsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: any[];
  pagination: Pagination | null;
  error: any | null;
}

export const initialSystemLogsState: SystemLogsState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
};
'@

# ==========================================================
# 8. FEATURE: Environment (UI Component)
# ==========================================================

# environment-list.component.ts
New-File "$BASE/system/environment/component/environment-list/environment-list.component.ts" @'
import { Component } from "@angular/core";
import { CommonModule } from "@angular/common";

@Component({
  selector: "app-environment-list",
  standalone: true,
  imports: [CommonModule],
  templateUrl: "./environment-list.component.html",
  styleUrl: "./environment-list.component.scss"
})
export class EnvironmentListComponent {}
'@

# environment-list.component.html
New-File "$BASE/system/environment/component/environment-list/environment-list.component.html" @'
<div class="environment-list-container">
  <h2>Quản lý Môi trường</h2>
  <p>Danh sách các môi trường (dev, staging, production) đang được cấu hình.</p>
</div>
'@

# environment-list.component.scss
New-File "$BASE/system/environment/component/environment-list/environment-list.component.scss" @'
.environment-list-container {
  padding: 16px;
}
'@

# ==========================================================
# 9. FEATURE: Reports
# ==========================================================

# reports.action.ts
New-File "$BASE/report/reports/store/reports.action.ts" @'
import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  ApiResponseListProcessPerformanceResponse,
  ApiResponseListServicePerformanceResponse,
  ApiResponseMapStringObject,
  ExportReportRequest
} from "../../../../core/api";

export interface ProcessPerformanceFilter {
  processDefinitionId?: string;
  from?: string;
  to?: string;
}

export interface ServicePerformanceFilter {
  from?: string;
  to?: string;
}

export const ReportsActions = createActionGroup({
  source: "Reports",
  events: {
    "Load Process Performance": props<{ filter: ProcessPerformanceFilter }>(),
    "Load Process Performance Success": props<{ response: ApiResponseListProcessPerformanceResponse }>(),
    "Load Process Performance Failure": props<{ error: any }>(),
    "Load Service Performance": props<{ filter: ServicePerformanceFilter }>(),
    "Load Service Performance Success": props<{ response: ApiResponseListServicePerformanceResponse }>(),
    "Load Service Performance Failure": props<{ error: any }>(),
    "Export": props<{ request: ExportReportRequest }>(),
    "Export Success": props<{ response: ApiResponseMapStringObject }>(),
    "Export Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
'@

# reports.effect.ts
New-File "$BASE/report/reports/store/reports.effect.ts" @'
import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { ReportsActions } from "./reports.action";
import { ReportService } from "../../../../core/api";

@Injectable()
export class ReportsEffects {
  constructor(
    private actions$: Actions,
    private reportService: ReportService,
  ) {}

  loadProcessPerformance$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.loadProcessPerformance),
      switchMap(({ filter }) =>
        this.reportService.processPerformance(
          "dev",
          filter.processDefinitionId,
          filter.from,
          filter.to
        ).pipe(
          map((response) => ReportsActions.loadProcessPerformanceSuccess({ response })),
          catchError((error) => of(ReportsActions.loadProcessPerformanceFailure({ error }))),
        ),
      ),
    ),
  );

  loadServicePerformance$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.loadServicePerformance),
      switchMap(({ filter }) =>
        this.reportService.servicePerformance(
          "dev",
          filter.from,
          filter.to
        ).pipe(
          map((response) => ReportsActions.loadServicePerformanceSuccess({ response })),
          catchError((error) => of(ReportsActions.loadServicePerformanceFailure({ error }))),
        ),
      ),
    ),
  );

  export$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.export),
      switchMap(({ request }) =>
        this.reportService.export1("dev", request).pipe(
          map((response) => ReportsActions.exportSuccess({ response: response.data! })),
          catchError((error) => of(ReportsActions.exportFailure({ error }))),
        ),
      ),
    ),
  );
}
'@

# reports.reducer.ts
New-File "$BASE/report/reports/store/reports.reducer.ts" @'
import { createReducer, on } from "@ngrx/store";
import { ReportsState, initialReportsState } from "../types/reports.state";
import { ReportsActions } from "./reports.action";

export const reportsReducer = createReducer(
  initialReportsState,
  on(ReportsActions.loadProcessPerformance, (state) => ({
    ...state,
    processPerformanceStatus: "loading",
    processPerformanceError: null,
  })),
  on(ReportsActions.loadProcessPerformanceSuccess, (state, { response }) => ({
    ...state,
    processPerformanceStatus: "succeeded",
    processPerformance: response.data || [],
  })),
  on(ReportsActions.loadProcessPerformanceFailure, (state, { error }) => ({
    ...state,
    processPerformanceStatus: "failed",
    processPerformanceError: error,
  })),
  on(ReportsActions.loadServicePerformance, (state) => ({
    ...state,
    servicePerformanceStatus: "loading",
    servicePerformanceError: null,
  })),
  on(ReportsActions.loadServicePerformanceSuccess, (state, { response }) => ({
    ...state,
    servicePerformanceStatus: "succeeded",
    servicePerformance: response.data || [],
  })),
  on(ReportsActions.loadServicePerformanceFailure, (state, { error }) => ({
    ...state,
    servicePerformanceStatus: "failed",
    servicePerformanceError: error,
  })),
  on(ReportsActions.export, (state) => ({
    ...state,
    exportStatus: "loading",
    exportError: null,
  })),
  on(ReportsActions.exportSuccess, (state, { response }) => ({
    ...state,
    exportStatus: "succeeded",
    exportResult: response,
  })),
  on(ReportsActions.exportFailure, (state, { error }) => ({
    ...state,
    exportStatus: "failed",
    exportError: error,
  })),
  on(ReportsActions.reset, () => ({
    ...initialReportsState,
  })),
);
'@

# reports.interface.ts
New-File "$BASE/report/reports/types/reports.interface.ts" @'
// Định nghĩa DTO, Request/Response body đặc thù cho reports tại đây
'@

# reports.state.ts
New-File "$BASE/report/reports/types/reports.state.ts" @'
import {
  ProcessPerformanceResponse,
  ServicePerformanceResponse
} from "../../../../core/api";

export interface ReportsState {
  processPerformanceStatus: "idle" | "loading" | "succeeded" | "failed";
  processPerformance: ProcessPerformanceResponse[];
  processPerformanceError: any | null;

  servicePerformanceStatus: "idle" | "loading" | "succeeded" | "failed";
  servicePerformance: ServicePerformanceResponse[];
  servicePerformanceError: any | null;

  exportStatus: "idle" | "loading" | "succeeded" | "failed";
  exportResult: any | null;
  exportError: any | null;
}

export const initialReportsState: ReportsState = {
  processPerformanceStatus: "idle",
  processPerformance: [],
  processPerformanceError: null,
  servicePerformanceStatus: "idle",
  servicePerformance: [],
  servicePerformanceError: null,
  exportStatus: "idle",
  exportResult: null,
  exportError: null,
};
'@

# ==========================================================
# 10. Cập nhật system.routes.ts
# ==========================================================

New-File "$BASE/system/system.routes.ts" @'
import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "system-settings",
    loadComponent: () => import("./system-settings/system-settings").then(m => m.SystemSettings)
  },
  {
    path: "system-logs",
    loadComponent: () => import("./system-logs/system-logs").then(m => m.SystemLogs)
  },
  {
    path: "auth-settings",
    loadComponent: () => import("./auth-settings/auth-settings").then(m => m.AuthSettings)
  },
  {
    path: "alerting-settings",
    loadComponent: () => import("./alerting-settings/alerting-settings").then(m => m.AlertingSettings)
  },
  {
    path: "webhooks",
    loadComponent: () => import("./webhook-list/webhook-list").then(m => m.WebhookList)
  },
  {
    path: "environments",
    loadComponent: () => import("./environment/component/environment-list/environment-list.component").then(m => m.EnvironmentListComponent)
  },
  {
    path: "",
    redirectTo: "system-settings",
    pathMatch: "full"
  }
];
'@

# ==========================================================
# 11. Cập nhật task.routes.ts
# ==========================================================

New-File "$BASE/task/task.routes.ts" @'
import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./task-list/task-list").then(m => m.TaskList)
  }
];
'@

# ==========================================================
# 12. Cập nhật report.routes.ts
# ==========================================================

New-File "$BASE/report/report.routes.ts" @'
import { Routes } from "@angular/router";

export const routes: Routes = [
  {
    path: "",
    loadComponent: () => import("./reports/reports").then(m => m.Reports)
  }
];
'@

Write-Host ""
Write-Host "=========================================="
Write-Host "HOAN THANH! Tất cả file đã được tạo."
Write-Host "Các feature đã được bổ sung store (action, effect, reducer, state):"
Write-Host "  - Task"
Write-Host "  - Audit Log"
Write-Host "  - System Settings"
Write-Host "  - Auth Settings"
Write-Host "  - Alerting Settings"
Write-Host "  - Webhook List"
Write-Host "  - System Logs"
Write-Host "  - Environment List (UI component)"
Write-Host "  - Reports"
Write-Host ""
Write-Host "Lưu ý: Đã sử dụng service từ core/api (OpenAPI generated)"
Write-Host "=========================================="