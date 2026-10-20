import { ChangeDetectionStrategy, Component, OnInit, OnDestroy, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { Subject, takeUntil } from 'rxjs';

import { ServiceDetailActions, ServiceDetailTab } from '../store/service-detail.action';
import { ServiceDetailState } from '../types/service-detail.state';
import { GroupedPermissionWorkerFilter, LiveStatsWorker, ProcessGroup, WorkerResponse } from '../../models';
import { EnvContextService } from '../../../../core/context/env-context.service';
import { WorkerSnapshot, WorkerStatusStore } from '../../worker-status.store';

import { ServiceHeroComponent } from './service-hero/service-hero.component';
import { ProcessPickerListComponent, ORPHAN_PROCESS_ID } from './process-picker-list/process-picker-list.component';
import { TopicGrantPickerComponent } from './topic-grant-picker/topic-grant-picker.component';
import {
  TopicPermissionTableComponent,
  PermissionTableRow,
} from './topic-permission-table/topic-permission-table.component';
import { ServiceSidebarComponent } from './service-sidebar/service-sidebar.component';
import { ServiceCredentialsModalComponent } from './service-credentials-modal/service-credentials-modal.component';
import { ServiceFailuresPanelComponent } from './service-failures-panel/service-failures-panel.component';
import { ServiceProcessPermissionsComponent } from './service-process-permissions/service-process-permissions.component';
import { ServiceAuditLogPanelComponent } from './service-audit-log-panel/service-audit-log-panel.component';
import { ServiceSdkVersionsComponent } from './service-sdk-versions/service-sdk-versions.component';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { ServiceLiveMonitorComponent } from './service-live-monitor/service-live-monitor.component';
import { ServiceTopicSummaryComponent } from './service-topic-summary/service-topic-summary.component';
import { ServiceSummary24hComponent } from './service-summary-24h/service-summary-24h.component';
import { LiveLayoutMode } from '../utils/layout.util';
import { ServiceMetricsDashboardComponent } from './service-metrics-dashboard/service-metrics-dashboard.component';
import { ProcessGrantModalComponent } from './process-grant-modal/process-grant-modal.component';

@Component({
  selector: 'app-service-detail',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    ServiceHeroComponent,
    ProcessPickerListComponent,
    TopicGrantPickerComponent,
    TopicPermissionTableComponent,
    ServiceSidebarComponent,
    ServiceCredentialsModalComponent,
    ServiceFailuresPanelComponent,
    ServiceProcessPermissionsComponent,
    ServiceAuditLogPanelComponent,
    ServiceSdkVersionsComponent,
    ServiceLiveMonitorComponent,
    ServiceTopicSummaryComponent,
    ServiceSummary24hComponent,
    ServiceMetricsDashboardComponent,
    ProcessGrantModalComponent,
  ],
  templateUrl: './service-detail.component.html',
  styleUrl: './service-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceDetailComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ serviceDetail: ServiceDetailState }>);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  protected readonly env = inject(EnvContextService);
  private readonly workerStatus = inject(WorkerStatusStore);
  protected readonly cache = inject(SharedCacheService);
  private readonly destroy$ = new Subject<void>();

  protected serviceId!: string;

  // ==========================================================================
  // Store signals
  // ==========================================================================
  private readonly state = this.store.selectSignal((s) => s.serviceDetail);
  protected readonly showProcessGrantModal = signal(false);

  protected readonly detail = computed(() => this.state()?.detail ?? null);
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly actionStatus = computed(() => this.state()?.actionStatus ?? 'idle');
  protected readonly actionError = computed(() => this.state()?.actionError ?? null);
  protected readonly credential = computed(() => this.state()?.credential ?? null);
  protected readonly healthCheckResult = computed(() => this.state()?.healthCheckResult ?? null);
  protected readonly activeWorkers = computed(() => this.state()?.activeWorkers ?? []);

  protected readonly liveStats = computed(() => this.state()?.liveStats?.data ?? null);
  protected readonly liveStatsStatus = computed(() => this.state()?.liveStats?.status ?? 'idle');
  protected readonly selectedLiveWorkerId = computed(() => this.state()?.liveStats?.selectedWorkerId ?? null);
  protected readonly liveLayoutOverride = computed(() => this.state()?.liveStats?.layoutOverride ?? null);
  protected readonly highlightedLiveTopic = computed(() => this.state()?.liveStats?.highlightedTopic ?? null);
  protected readonly metricsRange = computed(
    () =>
      this.state()?.metricsRange ?? {
        filter: {
          preset: '7d' as const,
          from: '',
          to: '',
          granularity: 'auto' as const,
          comparePrevious: false,
        },
        status: 'idle' as const,
        data: null,
        error: null,
      },
  );
  /**
   * Merge workers từ WS store (realtime) và live-stats (polling snapshot).
   * WS là source of truth khi đã có data.
   */
  protected readonly liveWorkers = computed(() => {
    const ws = this.workerStatus.workersOfService(this.serviceId);
    if (ws.length > 0) return ws;

    const stats = this.liveStats();
    if (!stats) return [];

    return (stats.workers as LiveStatsWorker[]).map((worker) => ({
      workerId: worker.workerId,
      serviceId: this.serviceId,
      topics: [...worker.listenedTopics],
      lastHeartbeat: worker.lastHeartbeat,
      status: 'online' as const,

      inFlight: worker.inFlight,
      maxJobs: worker.maxJobs,
      inFlightByTopic: new Map(Object.entries(worker.inFlightByTopic ?? {})),
      pulse: [],

      version: worker.version,
      zone: worker.zone,
      startedAt: worker.startedAt,
      oldestActiveLockedAt: worker.oldestActiveLockedAt,

      completed60s: worker.completed60s,
      failed60s: worker.failed60s,
      avgDurationMs60s: worker.avgDurationMs60s,
      p95DurationMs60s: worker.p95DurationMs60s,

      unresolvedIncidentCount: worker.unresolvedIncidentCount,
      recentIncidentIds: [...worker.recentIncidentIds],
    }));
  });

  protected onSelectLiveWorker(workerId: string | null): void {
    this.store.dispatch(ServiceDetailActions.selectLiveWorker({ workerId }));
  }

  protected onCloseLiveWorkerPanel(): void {
    this.store.dispatch(ServiceDetailActions.selectLiveWorker({ workerId: null }));
  }

  protected onHoverLiveTopic(topicName: string | null): void {
    this.store.dispatch(ServiceDetailActions.hoverLiveTopic({ topicName }));
  }

  protected onSetLayoutOverride(mode: LiveLayoutMode | null): void {
    this.store.dispatch(ServiceDetailActions.setLayoutOverride({ mode }));
  }

  /**
   * Pod đang được chọn (từ WS store), dùng cho detail panel.
   */
  protected readonly selectedLiveWorker = computed(() => {
    const id = this.selectedLiveWorkerId();
    if (!id) return null;
    return this.liveWorkers().find((w: WorkerSnapshot) => w.workerId === id) ?? null;
  });

  /**
   * Worker list hiển thị trong sidebar — ưu tiên realtime từ store,
   * fallback HTTP nếu store chưa có data.
   */
  protected readonly sidebarWorkers = computed<Array<{ workerId: string; lastHeartbeat: string | null }>>(() => {
    const sid = this.detail()?.service?.id;
    if (!sid) return [];

    const live: WorkerSnapshot[] = this.workerStatus.workersOfService(sid);
    if (live.length > 0) {
      return live.map((w: WorkerSnapshot) => ({
        workerId: w.workerId,
        lastHeartbeat: w.lastHeartbeat,
      }));
    }

    return this.activeWorkers().map((w: WorkerResponse) => ({
      workerId: w.workerId,
      lastHeartbeat: w.lastHeartbeat ?? null,
    }));
  });

  protected readonly healthCheckHistory = computed(() => this.state()?.healthCheckHistory ?? []);
  protected readonly activeTab = computed<ServiceDetailTab>(() => this.state()?.activeTab ?? 'operations');

  protected readonly recentFailures = computed(
    () => this.state()?.recentFailures ?? { status: 'idle' as const, items: [], error: null },
  );
  protected readonly serviceMetrics = computed(
    () => this.state()?.metrics ?? { status: 'idle' as const, items: [], error: null },
  );
  protected readonly processPermissions = computed(
    () => this.state()?.processPermissions ?? { status: 'idle' as const, items: [], error: null },
  );
  protected readonly lockedJobs = computed(() => this.state()?.lockedJobs ?? []);
  protected readonly topicPermissions = computed(() => this.state()?.topicPermissions);

  // ==========================================================================
  // Local UI state
  // ==========================================================================
  protected readonly selectedProcessId = signal<string | null>(null);
  protected readonly workerFilter = signal<GroupedPermissionWorkerFilter>('all');
  protected readonly revokingPermissionId = signal<string | null>(null);

  // ==========================================================================
  // Modals
  // ==========================================================================
  protected readonly showConfigModal = signal(false);
  protected readonly showIssueCredModal = signal(false);
  protected readonly showSecretModal = signal(false);
  protected readonly showSuspendModal = signal(false);
  protected readonly showUnregisterModal = signal(false);
  protected readonly isSecretCopied = signal(false);
  protected readonly showRevokeCredModal = signal(false);
  protected readonly revokingCredId = signal<string | null>(null);
  protected readonly showCredentialsModal = signal(false);

  protected readonly configForm: FormGroup;
  protected readonly issueCredForm: FormGroup;
  protected readonly suspendForm: FormGroup;
  protected readonly unregisterForm: FormGroup;
  protected readonly revokeCredForm: FormGroup;

  protected readonly copyStatus = signal<'idle' | 'success' | 'error'>('idle');

  // ==========================================================================
  // Computed — derived data for sub-components
  // ==========================================================================

  protected readonly selectedProcessGroup = computed(() => {
    const id = this.selectedProcessId();
    const data = this.topicPermissions()?.data;
    if (!id || !data) return null;
    if (id === ORPHAN_PROCESS_ID) return null;
    return data.processes.find((p: ProcessGroup) => p.processDefinitionId === id) ?? null;
  });

  protected readonly permissionRows = computed<PermissionTableRow[]>(() => {
    const data = this.topicPermissions()?.data;
    if (!data) return [];
    const rows: PermissionTableRow[] = [];

    for (const process of data.processes) {
      for (const topic of process.topics) {
        if (topic.permission) {
          rows.push({
            topicId: topic.topicId,
            topicName: topic.topicName,
            processName: process.processName,
            processKey: process.processKey,
            isOrphan: false,
            workerCount: topic.workerCount,
            grantedAt: topic.permission.grantedAt,
            grantedBy: topic.permission.grantedBy,
            permissionId: topic.permission.permissionId,
          });
        }
      }
    }

    for (const o of data.orphans) {
      rows.push({
        topicId: o.topicId,
        topicName: o.topicName,
        processName: 'Orphan',
        processKey: '',
        isOrphan: true,
        workerCount: o.workerCount,
        grantedAt: o.permission.grantedAt,
        grantedBy: o.permission.grantedBy,
        permissionId: o.permission.permissionId,
      });
    }

    return rows;
  });

  protected readonly currentActiveWorkerCount = computed(() => {
    const id = this.detail()?.service?.id;
    if (!id) return 0;
    return this.workerStatus.onlineCount(id);
  });

  protected readonly isOnline = computed(() => this.currentActiveWorkerCount() > 0);

  /**
   * Heartbeat mới nhất trong số worker đang chạy của service này.
   *
   * <p>Không đọc `service.lastHeartbeatAt` — field đó là legacy từ cơ chế REST
   * polling, không còn được cập nhật trong cơ chế WebSocket.
   */
  protected readonly lastHeartbeatAt = computed<string | null>(() => {
    const sid = this.detail()?.service?.id;
    if (!sid) return null;

    const live: string | null = this.workerStatus.latestHeartbeat(sid);
    if (live) return live;

    const timestamps: number[] = this.activeWorkers()
      .map((w: WorkerResponse) => w.lastHeartbeat)
      .filter((hb: string | null): hb is string => !!hb)
      .map((hb: string) => new Date(hb).getTime())
      .filter((t: number) => !Number.isNaN(t));

    return timestamps.length === 0 ? null : new Date(Math.max(...timestamps)).toISOString();
  });

  // ==========================================================================
  // Constructor
  // ==========================================================================
  constructor() {
    this.configForm = this.fb.group({
      displayName: ['', Validators.required],
      description: [''],
      communicationMode: ['', Validators.required],
      maxConcurrentTasks: [10, Validators.required],
      maxTasksPerSecond: [5.0, Validators.required],
    });

    this.issueCredForm = this.fb.group({
      label: [''],
      expiresInDays: [90, [Validators.required, Validators.min(1), Validators.max(3650)]],
      revokeExisting: [true],
    });

    this.suspendForm = this.fb.group({
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirm: [false, Validators.requiredTrue],
    });

    this.unregisterForm = this.fb.group({
      confirmId: ['', Validators.required],
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirm: [false, Validators.requiredTrue],
    });

    this.revokeCredForm = this.fb.group({
      reason: ['', [Validators.required, Validators.minLength(10)]],
      confirm: [false, Validators.requiredTrue],
    });

    // Sync config form khi detail load xong
    effect(() => {
      const d = this.detail();
      if (d) {
        this.configForm.patchValue(
          {
            displayName: d.service.displayName,
            description: d.service.description,
            communicationMode: d.service.communicationMode,
            maxConcurrentTasks: d.service.loadLimits.maxConcurrentTasks,
            maxTasksPerSecond: d.service.loadLimits.maxTasksPerSecond,
          },
          { emitEvent: false },
        );
      }
    });

    // Auto show secret dialog khi có credential mới
    effect(() => {
      if (this.credential()) {
        this.isSecretCopied.set(false);
        this.showSecretModal.set(true);
      }
    });

    // Đóng modals khi action succeeded
    effect(() => {
      if (this.actionStatus() === 'succeeded') {
        this.showConfigModal.set(false);
        this.showIssueCredModal.set(false);
        this.showSuspendModal.set(false);
        this.showUnregisterModal.set(false);
        this.showRevokeCredModal.set(false);
        this.showProcessGrantModal.set(false);
      }
    });

    // Auto-select process đầu tiên khi grouped data load xong lần đầu
    effect(() => {
      const data = this.topicPermissions()?.data;
      if (!data) return;
      if (this.selectedProcessId() !== null) return;
      if (data.processes.length > 0) {
        this.selectedProcessId.set(data.processes[0].processDefinitionId);
      } else if (data.orphans.length > 0) {
        this.selectedProcessId.set(ORPHAN_PROCESS_ID);
      }
    });
  }

  // ==========================================================================
  // Lifecycle
  // ==========================================================================
  ngOnInit(): void {
    this.serviceId = this.route.snapshot.paramMap.get('id') ?? '';
    if (!this.serviceId) return;

    this.store.dispatch(ServiceDetailActions.loadDetail({ id: this.serviceId }));
    this.store.dispatch(ServiceDetailActions.loadWorkersForService({ serviceId: this.serviceId }));
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.store.dispatch(ServiceDetailActions.reset());
    this.store.dispatch(ServiceDetailActions.stopLiveStatsPolling());
    this.store.dispatch(ServiceDetailActions.reset());
  }

  // ==========================================================================
  // Split view — process picker
  // ==========================================================================
  protected onSelectProcess(processId: string): void {
    this.selectedProcessId.set(processId);
  }

  // ==========================================================================
  // Split view — topic grant picker
  // ==========================================================================
  protected onToggleTopic(topicId: string): void {
    this.store.dispatch(ServiceDetailActions.toggleTopicSelection({ topicId }));
  }

  protected onSelectAllTopics(topicIds: string[]): void {
    this.store.dispatch(ServiceDetailActions.selectAllVisibleTopics({ topicIds }));
  }

  protected onClearSelection(): void {
    this.store.dispatch(ServiceDetailActions.clearTopicSelection());
  }

  protected onChangeWorkerFilter(filter: GroupedPermissionWorkerFilter): void {
    this.workerFilter.set(filter);
  }

  protected onBulkGrant(): void {
    const ids = this.topicPermissions()?.selectedTopicIds ?? [];
    if (ids.length === 0) return;
    this.store.dispatch(
      ServiceDetailActions.bulkGrantTopicPermissions({
        serviceId: this.serviceId,
        topicIds: [...ids],
      }),
    );
  }
  protected onSetTab(tab: ServiceDetailTab): void {
    this.store.dispatch(ServiceDetailActions.setActiveTab({ tab }));
  }

  protected onFailureBucketClick(payload: { bucket: string; value: number }): void {
    // Phase 3: mở side panel list job failed thuộc bucket này.
    // Tạm thời no-op để không gây nhầm lẫn.
  }

  protected onViewJobs(): void {
    void this.router.navigate(['/tasks'], { queryParams: { lockedByServiceId: this.serviceId } });
  }

  protected onViewIncidents(): void {
    void this.router.navigate(['/incidents'], { queryParams: { lockedByServiceId: this.serviceId } });
  }
  protected resolveOwnerTeamName(teamId: string | null): string | null {
    if (!teamId) return null;
    return this.cache.teams().find((t) => t.id === teamId)?.displayName ?? null;
  }
  // ==========================================================================
  // Read-only table — revoke
  // ==========================================================================
  protected onRevokePermission(permissionId: string): void {
    if (this.revokingPermissionId() !== null) return;
    if (!window.confirm('Thu hồi quyền này? Worker đang listen topic sẽ bị ảnh hưởng.')) return;
    this.revokingPermissionId.set(permissionId);
    this.store.dispatch(
      ServiceDetailActions.revokeTopicPermission({
        id: this.serviceId,
        permissionId,
      }),
    );
  }

  protected openProcessGrantModal(): void {
    this.showProcessGrantModal.set(true);
  }

  protected closeProcessGrantModal(): void {
    this.showProcessGrantModal.set(false);
  }

  protected onProcessGrantSubmit(payload: { processDefinitionIds: string[]; reason: string }): void {
    this.store.dispatch(
      ServiceDetailActions.updateProcessPermissions({
        id: this.serviceId,
        request: {
          processDefinitionIds: payload.processDefinitionIds,
          reason: payload.reason,
        },
      }),
    );
  }

  // ==========================================================================
  // Hero actions
  // ==========================================================================
  protected onHealthCheck(): void {
    this.store.dispatch(ServiceDetailActions.healthCheck({ id: this.serviceId }));
  }

  protected openIssueCredModal(): void {
    this.issueCredForm.reset({ label: '', expiresInDays: 90, revokeExisting: true });
    this.showIssueCredModal.set(true);
  }

  protected openConfigModal(): void {
    this.showConfigModal.set(true);
  }

  protected openSuspendModal(): void {
    this.suspendForm.reset({ reason: '', confirm: false });
    this.showSuspendModal.set(true);
  }

  protected onActivate(): void {
    this.store.dispatch(ServiceDetailActions.activateService({ id: this.serviceId }));
  }

  protected openUnregisterModal(): void {
    this.unregisterForm.reset({ confirmId: '', reason: '', confirm: false });
    this.showUnregisterModal.set(true);
  }

  // ==========================================================================
  // Sidebar actions
  // ==========================================================================
  protected onViewAllCredentials(): void {
    this.showCredentialsModal.set(true);
  }

  protected onCloseCredentialsModal(): void {
    this.showCredentialsModal.set(false);
  }

  protected onIssueFromCredentialsModal(): void {
    this.showCredentialsModal.set(false);
    this.openIssueCredModal();
  }

  protected onViewWorker(workerId: string): void {
    void this.router.navigate(['/services/workers'], {
      queryParams: { serviceId: this.serviceId, workerId },
    });
  }

  protected onViewAllWorkers(): void {
    void this.router.navigate(['/services/workers'], {
      queryParams: { serviceId: this.serviceId },
    });
  }

  // ==========================================================================
  // Credential modals
  // ==========================================================================
  protected onIssueCredSubmit(): void {
    if (this.issueCredForm.invalid) return;
    this.store.dispatch(
      ServiceDetailActions.issueCredential({
        id: this.serviceId,
        request: this.issueCredForm.value,
      }),
    );
  }

  protected openRevokeCredModal(credId: string): void {
    this.revokingCredId.set(credId);
    this.revokeCredForm.reset({ reason: '', confirm: false });
    this.showRevokeCredModal.set(true);
  }

  protected onRevokeCredSubmit(): void {
    if (this.revokeCredForm.invalid) return;
    const credId = this.revokingCredId();
    if (!credId) return;
    this.store.dispatch(
      ServiceDetailActions.revokeCredential({
        id: this.serviceId,
        credId,
        reason: this.revokeCredForm.value.reason,
      }),
    );
  }

  // ==========================================================================
  // Other modals
  // ==========================================================================
  protected onSuspendSubmit(): void {
    if (this.suspendForm.invalid) return;
    this.store.dispatch(
      ServiceDetailActions.suspendService({
        id: this.serviceId,
        reason: this.suspendForm.value.reason,
      }),
    );
  }

  protected onConfigSubmit(): void {
    if (this.configForm.invalid) return;
    this.store.dispatch(
      ServiceDetailActions.updateService({
        id: this.serviceId,
        request: this.configForm.value,
      }),
    );
  }

  protected onUnregisterSubmit(): void {
    if (this.unregisterForm.invalid) return;
    const inputId = this.unregisterForm.value.confirmId;
    const actualId = this.detail()?.service.serviceId;

    if (inputId !== actualId) {
      alert('Service ID mismatch');
      return;
    }

    this.store.dispatch(
      ServiceDetailActions.unregisterService({
        id: this.serviceId,
        reason: this.unregisterForm.value.reason,
        confirmId: inputId,
      }),
    );

    setTimeout(() => this.router.navigate(['/services']), 500);
  }

  // ==========================================================================
  // Copy secret
  // ==========================================================================
  async copySecret(secret: string | null | undefined): Promise<void> {
    if (!secret) {
      this.copyStatus.set('error');
      return;
    }
    try {
      await navigator.clipboard.writeText(secret);
      this.copyStatus.set('success');
    } catch {
      this.copyStatus.set('error');
    }
  }

  // ==========================================================================
  // Template helpers
  // ==========================================================================
  protected readonly isLastCredential = computed(() => (this.detail()?.credentials?.length ?? 0) === 1);
}
