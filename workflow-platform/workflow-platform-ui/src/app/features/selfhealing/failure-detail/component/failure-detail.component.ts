import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { Subscription } from 'rxjs';
import { RemediationService } from '../../services/remediation.service';
import type { PolicyDryRunResult } from '../../services/remediation.service';
import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from '../../../../core/feature-flags/feature-flag.token';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { EvidenceViewerComponent } from '../../share/evidence-viewer.component';
import { FailureHeaderComponent } from './failure-header.component';
import { ImpactPanelComponent } from './impact-panel.component';
import { PrecedentsPanelComponent } from './precedents-panel.component';
import { EvidencePanelComponent } from './evidence-panel.component';
import { ContextPackPanelComponent } from './context-pack-panel.component';
import { InvestigationPanelComponent } from './investigation-panel.component'; // MỚI
import { ApproveRemediationModalComponent } from '../modal/approve-remediation-modal.component';
import { RejectRemediationModalComponent } from '../modal/reject-remediation-modal.component';
import { EscalateFailureModalComponent } from '../modal/escalate-failure-modal.component';
import { DryRunPreviewModalComponent } from '../modal/dry-run-preview-modal.component';
import { FailureDetailActions } from '../store/failure-detail.action';
import { selectFailureDetailState } from '../store/failure-detail.reducer';
import { selectAgentSessionState } from '../store/agent-session.reducer';
import type { FailureDetailState } from '../types/failure-detail.state';
import type { AgentSessionState } from '../types/agent-session.state';
import type { AgentStepView, ProposedAction } from '../../models';
import { SelfhealingRealtimeStore } from '../../selfhealing-realtime.store';
import { AgentSessionActions } from '../store/agent-session.action';
import { AgentTraceTimelineComponent } from './agent-trace-timeline.component';
import { AgentReportViewComponent } from './agent-report-view.component';

type DetailTab = 'investigate' | 'trace' | 'report' | 'impact' | 'evidence';

interface PendingApproval {
  readonly runId: string;
  readonly toolName: string;
  readonly rationale: string | null;
  readonly riskTier: string | null;
}

interface RootState {
  failureDetail: FailureDetailState;
  agentSession: AgentSessionState;
}

@Component({
  selector: 'app-failure-detail',
  standalone: true,
  imports: [
    FormsModule,
    TranslatePipe,
    FailureHeaderComponent,
    ImpactPanelComponent,
    PrecedentsPanelComponent,
    EvidencePanelComponent,
    ContextPackPanelComponent,
    InvestigationPanelComponent,
    EvidenceViewerComponent,
    ApproveRemediationModalComponent,
    RejectRemediationModalComponent,
    EscalateFailureModalComponent,
    DryRunPreviewModalComponent,
    AgentTraceTimelineComponent,
    AgentReportViewComponent,
  ],
  templateUrl: './failure-detail.component.html',
  styleUrl: './failure-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FailureDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(Store<RootState>);
  private readonly toast = inject(ToastService);
  private readonly flags = inject(FEATURE_FLAGS, { optional: true }) ?? DEFAULT_FEATURE_FLAGS;
  private readonly realtimeStore = inject(SelfhealingRealtimeStore);

  private readonly state = this.store.selectSignal(selectFailureDetailState);
  private readonly agentState = this.store.selectSignal(selectAgentSessionState);
  private readonly remediationService = inject(RemediationService);
  private readonly subscriptions = new Subscription();
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly detail = computed(() => this.state()?.detail ?? null);
  protected readonly error = computed(() => this.state()?.error ?? null);
  protected readonly agentReport = computed(() => this.agentState()?.report ?? null);
  protected readonly agentReportStatus = computed(() => this.agentState()?.reportStatus ?? 'idle');
  protected readonly approveModal = computed(() => this.state()?.approveModal);
  protected readonly rejectModal = computed(() => this.state()?.rejectModal);
  protected readonly escalateModal = computed(() => this.state()?.escalateModal);
  protected readonly dryRunModal = computed(() => this.state()?.dryRunModal);
  protected readonly evidenceViewer = computed(() => this.state()?.evidenceViewer);

  protected readonly degradedMode = !this.flags.selfhealingAiEnabled;

  // Mặc định vào tab Điều tra
  protected readonly activeTab = signal<DetailTab>('investigate');
  protected readonly rejectingRunId = signal<string | null>(null);
  protected readonly rejectReason = signal('');
  protected readonly retryPolicyCheck = signal<{
    loading: boolean;
    result: PolicyDryRunResult | null;
    error: string | null;
  }>({
    loading: false,
    result: null,
    error: null,
  });
  protected readonly pendingApproval = computed<PendingApproval | null>(() => {
    const a = this.agentState();
    if (!a) return null;
    for (const s of a.sessions) {
      if (s.status !== 'WAITING_APPROVAL') continue;
      for (let i = s.steps.length - 1; i >= 0; i--) {
        const step = s.steps[i];
        if (step.type !== 'TOOL_RESULT' || !step.toolResult) continue;
        const tr = step.toolResult as Record<string, unknown>;
        if (tr['status'] === 'awaiting_approval' && typeof tr['runId'] === 'string') {
          return {
            runId: tr['runId'] as string,
            toolName: step.toolName ?? 'unknown',
            rationale: findRationale(s.steps, i, step.toolName),
            riskTier: step.riskTier,
          };
        }
      }
    }
    return null;
  });

  protected readonly approveAction = computed<ProposedAction | null>(() => {
    const m = this.approveModal();
    if (!m?.actionId) return null;
    return this.detail()?.proposedActions.find((a) => a.id === m.actionId) ?? null;
  });

  protected readonly rejectAction = computed<ProposedAction | null>(() => {
    const m = this.rejectModal();
    if (!m?.actionId) return null;
    return this.detail()?.proposedActions.find((a) => a.id === m.actionId) ?? null;
  });

  protected readonly evidenceContent = computed<unknown>(() => {
    const id = this.evidenceViewer()?.evidenceId;
    if (!id) return null;
    const f = this.detail()?.findings.find((x) => x.evidenceId === id);
    return f?.dataRef ?? null;
  });

  private failureId = '';

  ngOnInit(): void {
    this.failureId = this.route.snapshot.paramMap.get('id') ?? '';
    if (this.failureId) {
      this.store.dispatch(FailureDetailActions.loadDetail({ id: this.failureId }));
      this.realtimeStore.startForDetail(this.failureId);
    }
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
    this.realtimeStore.stop();
    this.store.dispatch(FailureDetailActions.reset());
  }

  protected setTab(tab: DetailTab): void {
    this.activeTab.set(tab);
    if (tab === 'report' && !this.agentReport()) {
      this.onLoadReport();
    }
  }
  protected onLoadReport(): void {
    const s = this.agentState()?.selectedSessionId;
    if (!s) return;
    this.store.dispatch(AgentSessionActions.loadReport({ sessionId: s }));
  }

  protected onCopyReport(): void {
    const md = this.agentReport()?.markdown;
    if (!md) return;
    try {
      navigator.clipboard.writeText(md);
      this.toast.success('Đã copy report');
    } catch {
      this.toast.error('Không copy được');
    }
  }

  // ─── Header events ─────────────────────────────
  protected onRefresh(): void {
    this.store.dispatch(FailureDetailActions.refresh());
  }

  protected onEscalate(): void {
    this.store.dispatch(FailureDetailActions.openEscalateModal());
  }

  protected onVerifyNow(): void {
    if (!this.failureId) return;
    this.store.dispatch(FailureDetailActions.verifyNow({ failureId: this.failureId }));
  }

  protected onCheckRetryPolicy(): void {
    if (!this.failureId || this.retryPolicyCheck().loading) return;

    this.retryPolicyCheck.set({
      loading: true,
      result: null,
      error: null,
    });

    const sub = this.remediationService.dryRunRetryPolicy(this.failureId).subscribe({
      next: (response) => {
        if (!response.data) {
          this.retryPolicyCheck.set({
            loading: false,
            result: null,
            error: 'API không trả về dữ liệu Dry Run.',
          });
          return;
        }

        this.retryPolicyCheck.set({
          loading: false,
          result: response.data,
          error: null,
        });
      },
      error: (err: unknown) => {
        this.retryPolicyCheck.set({
          loading: false,
          result: null,
          error: err instanceof Error ? err.message : 'Không thể kiểm tra Policy Gate.',
        });
      },
    });

    this.subscriptions.add(sub);
  }

  // ─── Pending approval banner ───────────────────
  protected onApprovePending(runId: string): void {
    if (!this.failureId) return;
    this.store.dispatch(FailureDetailActions.approveAgentRun({ failureId: this.failureId, runId }));
    this.toast.success('Đã gửi yêu cầu duyệt');
  }

  protected startReject(runId: string): void {
    this.rejectingRunId.set(runId);
    this.rejectReason.set('');
  }

  protected cancelReject(): void {
    this.rejectingRunId.set(null);
    this.rejectReason.set('');
  }

  protected submitReject(runId: string): void {
    const reason = this.rejectReason().trim();
    if (!reason) {
      this.toast.warning('Vui lòng nhập lý do từ chối');
      return;
    }
    if (!this.failureId) return;
    this.store.dispatch(FailureDetailActions.rejectAgentRun({ failureId: this.failureId, runId, reason }));
    this.rejectingRunId.set(null);
    this.rejectReason.set('');
    this.toast.success('Đã từ chối hành động');
  }

  // ─── Proposed actions (legacy flow - vẫn giữ lại để ko lỗi TS, nhưng ko dùng ở UI mới) ────────────
  protected onApproveAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openApproveModal({ actionId }));
  }

  protected onRejectAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openRejectModal({ actionId }));
  }

  protected onDryRunAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openDryRunModal({ actionId }));
  }

  // ─── Evidence viewer ───────────────────────────
  protected onEvidenceClick(evidenceId: string): void {
    this.store.dispatch(FailureDetailActions.openEvidenceViewer({ evidenceId }));
  }

  protected onCloseEvidenceViewer(): void {
    this.store.dispatch(FailureDetailActions.closeEvidenceViewer());
  }

  // ─── Legacy approve modal ──────────────────────
  protected onCloseApprove(): void {
    this.store.dispatch(FailureDetailActions.closeApproveModal());
  }

  protected onConfirmApprove(): void {
    const m = this.approveModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(FailureDetailActions.approveAction({ failureId: this.failureId, actionId: m.actionId }));
    this.toast.success('Đã gửi yêu cầu thực thi hành động');
  }

  // ─── Legacy reject modal ───────────────────────
  protected onCloseReject(): void {
    this.store.dispatch(FailureDetailActions.closeRejectModal());
  }

  protected onConfirmReject(reason: string): void {
    const m = this.rejectModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(FailureDetailActions.rejectAction({ failureId: this.failureId, actionId: m.actionId, reason }));
    this.toast.success('Đã từ chối hành động');
  }

  // ─── Escalate modal ────────────────────────────
  protected onCloseEscalate(): void {
    this.store.dispatch(FailureDetailActions.closeEscalateModal());
  }

  protected onConfirmEscalate(payload: { reason: string; assignee?: string }): void {
    if (!this.failureId) return;
    this.store.dispatch(
      FailureDetailActions.escalate({
        failureId: this.failureId,
        reason: payload.reason,
        assignee: payload.assignee,
      }),
    );
    this.toast.success('Đã escalate sự cố');
  }

  // ─── Dry-run modal ─────────────────────────────
  protected onCloseDryRun(): void {
    this.store.dispatch(FailureDetailActions.closeDryRunModal());
  }

  protected onRunDryRun(): void {
    const m = this.dryRunModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(FailureDetailActions.runDryRun({ failureId: this.failureId, actionId: m.actionId }));
  }
}

function findRationale(steps: readonly AgentStepView[], resultIndex: number, toolName: string | null): string | null {
  for (let j = resultIndex - 1; j >= 0; j--) {
    const st = steps[j];
    if (st.type !== 'TOOL_CALL' || st.toolName !== toolName) continue;
    const args = st.toolArgs as Record<string, unknown> | null;
    if (args && typeof args['rationale'] === 'string') return args['rationale'];
    return null;
  }
  return null;
}
