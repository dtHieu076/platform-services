import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from '../../../../core/feature-flags/feature-flag.token';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { EvidenceViewerComponent } from '../../share/evidence-viewer.component';
import { DiagnosisPanelComponent } from './diagnosis-panel.component';
import { EvidencePanelComponent } from './evidence-panel.component';
import { FailureHeaderComponent } from './failure-header.component';
import { FailureTimelineComponent } from './failure-timeline.component';
import { ImpactPanelComponent } from './impact-panel.component';
import { PrecedentsPanelComponent } from './precedents-panel.component';
import { ProposedActionsComponent } from './proposed-actions.component';
import { ApproveRemediationModalComponent } from '../modal/approve-remediation-modal.component';
import { RejectRemediationModalComponent } from '../modal/reject-remediation-modal.component';
import { EscalateFailureModalComponent } from '../modal/escalate-failure-modal.component';
import { DryRunPreviewModalComponent } from '../modal/dry-run-preview-modal.component';
import { FailureDetailActions } from '../store/failure-detail.action';
import { selectFailureDetailState } from '../store/failure-detail.reducer';
import type { FailureDetailState } from '../types/failure-detail.state';
import type { ProposedAction } from '../../models';
import { SelfhealingRealtimeStore } from '../../selfhealing-realtime.store';
import { ContextPackPanelComponent } from './context-pack-panel.component';
import { AgentSessionPanelComponent } from './agent-session-panel.component';

@Component({
  selector: 'app-failure-detail',
  standalone: true,
  imports: [
    TranslatePipe,
    FailureHeaderComponent,
    DiagnosisPanelComponent,
    EvidencePanelComponent,
    ImpactPanelComponent,
    ProposedActionsComponent,
    PrecedentsPanelComponent,
    FailureTimelineComponent,
    EvidenceViewerComponent,
    ApproveRemediationModalComponent,
    RejectRemediationModalComponent,
    EscalateFailureModalComponent,
    DryRunPreviewModalComponent,
    ContextPackPanelComponent,
    AgentSessionPanelComponent,
  ],
  templateUrl: './failure-detail.component.html',
  styleUrl: './failure-detail.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FailureDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly store = inject(Store<{ failureDetail: FailureDetailState }>);
  private readonly toast = inject(ToastService);
  private readonly flags = inject(FEATURE_FLAGS, { optional: true }) ?? DEFAULT_FEATURE_FLAGS;
  private readonly realtimeStore = inject(SelfhealingRealtimeStore);

  private readonly state = this.store.selectSignal(selectFailureDetailState);

  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly detail = computed(() => this.state()?.detail ?? null);
  protected readonly error = computed(() => this.state()?.error ?? null);

  protected readonly approveModal = computed(() => this.state()?.approveModal);
  protected readonly rejectModal = computed(() => this.state()?.rejectModal);
  protected readonly escalateModal = computed(() => this.state()?.escalateModal);
  protected readonly dryRunModal = computed(() => this.state()?.dryRunModal);
  protected readonly evidenceViewer = computed(() => this.state()?.evidenceViewer);

  protected readonly degradedMode = !this.flags.selfhealingAiEnabled;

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
    this.realtimeStore.stop();
    this.store.dispatch(FailureDetailActions.reset());
  }

  // ============================================================
  // Header events
  // ============================================================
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

  // ============================================================
  // Proposed actions
  // ============================================================
  protected onApproveAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openApproveModal({ actionId }));
  }

  protected onRejectAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openRejectModal({ actionId }));
  }

  protected onDryRunAction(actionId: string): void {
    this.store.dispatch(FailureDetailActions.openDryRunModal({ actionId }));
  }

  // ============================================================
  // Evidence viewer
  // ============================================================
  protected onEvidenceClick(evidenceId: string): void {
    this.store.dispatch(FailureDetailActions.openEvidenceViewer({ evidenceId }));
  }

  protected onCloseEvidenceViewer(): void {
    this.store.dispatch(FailureDetailActions.closeEvidenceViewer());
  }

  // ============================================================
  // Approve modal
  // ============================================================
  protected onCloseApprove(): void {
    this.store.dispatch(FailureDetailActions.closeApproveModal());
  }

  protected onConfirmApprove(): void {
    const m = this.approveModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(
      FailureDetailActions.approveAction({
        failureId: this.failureId,
        actionId: m.actionId,
      }),
    );
    this.toast.success('Đã gửi yêu cầu thực thi hành động');
  }

  // ============================================================
  // Reject modal
  // ============================================================
  protected onCloseReject(): void {
    this.store.dispatch(FailureDetailActions.closeRejectModal());
  }

  protected onConfirmReject(reason: string): void {
    const m = this.rejectModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(
      FailureDetailActions.rejectAction({
        failureId: this.failureId,
        actionId: m.actionId,
        reason,
      }),
    );
    this.toast.success('Đã từ chối hành động');
  }

  // ============================================================
  // Escalate modal
  // ============================================================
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

  // ============================================================
  // Dry-run modal
  // ============================================================
  protected onCloseDryRun(): void {
    this.store.dispatch(FailureDetailActions.closeDryRunModal());
  }

  protected onRunDryRun(): void {
    const m = this.dryRunModal();
    if (!m?.actionId || !this.failureId) return;
    this.store.dispatch(
      FailureDetailActions.runDryRun({
        failureId: this.failureId,
        actionId: m.actionId,
      }),
    );
  }
}
