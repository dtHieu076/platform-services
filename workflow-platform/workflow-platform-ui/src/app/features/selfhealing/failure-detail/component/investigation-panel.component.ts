import { ChangeDetectionStrategy, Component, OnDestroy, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { JsonPipe } from '@angular/common';
import { Store } from '@ngrx/store';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { APP_ICONS } from '../../../../share/icon/icons.token';
import { PlanBubbleComponent } from './plan-bubble.component';
import { PlanPanelComponent } from './plan-panel.component';
import { AgentSessionActions } from '../store/agent-session.action';
import { selectAgentSessionState } from '../store/agent-session.reducer';
import { FailureDetailActions } from '../store/failure-detail.action';
import { selectFailureDetailState } from '../store/failure-detail.reducer';
import type { AgentSession, AgentStepView } from '../../models';
import type { AgentSessionState } from '../types/agent-session.state';
@Component({
  selector: 'app-investigation-panel',
  standalone: true,
  imports: [FormsModule, DateRelativePipe, JsonPipe, PlanBubbleComponent, PlanPanelComponent],
  templateUrl: './investigation-panel.component.html',
  styleUrl: './investigation-panel.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class InvestigationPanelComponent implements OnDestroy {
  readonly failureId = input.required<string>();
  private readonly store = inject(Store<{ agentSession: AgentSessionState }>);
  private readonly state = this.store.selectSignal(selectAgentSessionState);
  private readonly failureDetailState = this.store.selectSignal(selectFailureDetailState);
  protected readonly icons = inject(APP_ICONS);
  protected readonly sessions = computed(() => this.state()?.sessions ?? []);
  protected readonly selectedId = computed(() => this.state()?.selectedSessionId ?? null);
  protected readonly actionStatus = computed(() => this.state()?.actionStatus ?? 'idle');
  protected readonly approveStatus = computed(() => this.failureDetailState()?.agentRunApprovalStatus ?? 'idle');
  // FIX #2 — ưu tiên detail (có steps) trước list (không steps)
  protected readonly selectedSession = computed<AgentSession | null>(() => {
    const id = this.selectedId();
    if (!id) return null;
    const detail = this.state()?.detail;
    if (detail && detail.id === id) {
      return detail;
    }
    return this.sessions().find((s) => s.id === id) ?? null;
  });
  protected readonly answerText = signal('');
  protected readonly expandedSteps = signal<Set<string>>(new Set());
  protected readonly planOpen = signal(false);
  private userToggledPlan = false;
  protected readonly plan = computed(() => this.selectedSession()?.plan ?? null);
  protected canResumeSession = computed(() => {
    const session = this.selectedSession();

    return (
      !!session &&
      session.status === 'COMPLETED' &&
      session.outcome === 'HANDED_OFF' &&
      session.steps.some((step) => step.type === 'SYSTEM_NOTE' && step.content?.includes('Mã lý do: MAX_STEPS_REACHED'))
    );
  });
  protected readonly showPlanPanel = computed(() => this.plan() !== null && this.planOpen());
  protected readonly planProgress = computed(() => {
    const p = this.plan();
    if (!p) return null;
    const total = p.steps.length;
    const done = p.steps.filter((s) => s.status === 'DONE' || s.status === 'SKIPPED').length;
    const inProgress = p.steps.filter((s) => s.status === 'IN_PROGRESS').length;
    const current = p.steps.find((s) => s.status === 'IN_PROGRESS') ?? p.steps[done] ?? null;
    return {
      total,
      done,
      inProgress,
      currentStepIndex: current ? current.index + 1 : done,
    };
  });
  protected readonly planBadgeText = computed(() => {
    const p = this.planProgress();
    if (!p) return 'Chưa có kế hoạch';
    if (p.inProgress > 0) return `Bước ${p.currentStepIndex}/${p.total}`;
    if (p.done === p.total) return `Xong ${p.total}/${p.total}`;
    return `Bước ${p.done}/${p.total}`;
  });
  private pollingTimer?: ReturnType<typeof setInterval>;
  constructor() {
    // Load danh sách session khi vào trang
    effect(() => {
      const id = this.failureId();
      if (id) {
        this.store.dispatch(AgentSessionActions.loadSessions({ failureId: id }));
      }
    });
    effect(() => {
      const state = this.state();
      const sessions = state?.sessions ?? [];
      const selectedId = state?.selectedSessionId ?? null;
      const currentDetail = state?.detail;
      const detailStatus = state?.detailStatus;
      if (sessions.length === 0) return;
      const targetId = selectedId ?? sessions[0].id;
      const hasDetail = currentDetail?.id === targetId && detailStatus === 'succeeded';
      if (!hasDetail && detailStatus !== 'loading') {
        queueMicrotask(() => {
          this.store.dispatch(AgentSessionActions.selectSession({ sessionId: targetId }));
          this.store.dispatch(AgentSessionActions.loadDetail({ sessionId: targetId }));
        });
      }
    });
    effect(() => {
      const session = this.selectedSession();
      const isActive =
        session &&
        (session.status === 'RUNNING' ||
          session.status === 'QUEUED' ||
          session.status === 'WAITING_HUMAN' ||
          session.status === 'WAITING_APPROVAL' ||
          session.status === 'WAITING_OBSERVATION');
      if (this.pollingTimer) {
        clearInterval(this.pollingTimer);
        this.pollingTimer = undefined;
      }
      if (isActive && session) {
        const sessionId = session.id;
        this.pollingTimer = setInterval(() => {
          this.store.dispatch(AgentSessionActions.loadDetail({ sessionId }));
        }, 3000);
      }
    });
    effect(() => {
      if (this.userToggledPlan) return;
      const session = this.selectedSession();
      const plan = this.plan();
      if (!session || !plan) {
        this.planOpen.set(false);
        return;
      }
      const active =
        session.status === 'RUNNING' ||
        session.status === 'WAITING_APPROVAL' ||
        session.status === 'WAITING_HUMAN' ||
        session.status === 'WAITING_OBSERVATION';
      this.planOpen.set(active);
    });
  }
  ngOnDestroy(): void {
    if (this.pollingTimer) {
      clearInterval(this.pollingTimer);
      this.pollingTimer = undefined;
    }
  }
  protected selectSession(id: string): void {
    this.userToggledPlan = false;
    this.store.dispatch(AgentSessionActions.selectSession({ sessionId: id }));
    this.store.dispatch(AgentSessionActions.loadDetail({ sessionId: id }));
  }
  protected startInvestigation(): void {
    this.store.dispatch(AgentSessionActions.startInvestigation({ failureId: this.failureId() }));
  }
  protected resumeSession(): void {
    const session = this.selectedSession();

    if (!session || !this.canResumeSession()) {
      return;
    }

    this.store.dispatch(
      AgentSessionActions.resumeSession({
        sessionId: session.id,
      }),
    );
  }
  protected toggleStep(stepSeq: number | string): void {
    this.expandedSteps.update((set) => {
      const next = new Set(set);
      const key = String(stepSeq);
      if (next.has(key)) next.delete(key);
      else next.add(key);
      return next;
    });
  }
  protected isStepExpanded(stepSeq: number | string): boolean {
    return this.expandedSteps().has(String(stepSeq));
  }
  // ─── Phân loại step để quyết định layout trái/phải/center ───────────
  // Bên PHẢI = Agent actions (tool call/result, ask human)
  // Bên TRÁI = LLM text, Human answer
  // Center   = System note
  protected isLlmText(step: AgentStepView): boolean {
    return (step.type === 'MODEL_TURN' || step.type === 'REASONING') && !!step.content;
  }
  protected isAgentAction(step: AgentStepView): boolean {
    return step.type === 'TOOL_CALL' || step.type === 'TOOL_RESULT' || this.isHumanRequest(step);
  }
  protected isHumanAnswer(step: AgentStepView): boolean {
    return step.type === 'HUMAN_ANSWER';
  }
  protected isSystemNote(step: AgentStepView): boolean {
    return step.type === 'SYSTEM_NOTE' && !this.isHumanRequest(step);
  }
  protected isHumanRequest(step: AgentStepView): boolean {
    return step.type === 'SYSTEM_NOTE' && !!step.content?.startsWith('[ASK_HUMAN]');
  }
  protected isPlanAction(step: AgentStepView): boolean {
    if (step.type !== 'TOOL_RESULT') return false;
    const name = step.toolName;
    return name === 'make_plan' || name === 'update_plan_step' || name === 'abandon_plan';
  }
  protected togglePlanPanel(): void {
    this.userToggledPlan = true;
    this.planOpen.update((v) => !v);
  }
  protected closePlanPanel(): void {
    this.userToggledPlan = true;
    this.planOpen.set(false);
  }
  protected getHumanQuestion(step: AgentStepView): string {
    return step.content?.replace('[ASK_HUMAN]', '').trim() ?? '';
  }
  protected isAwaitingApproval(step: AgentStepView): boolean {
    if (step.type !== 'TOOL_RESULT' || !step.toolResult) return false;
    return (step.toolResult as Record<string, unknown>)['status'] === 'awaiting_approval';
  }
  protected getRunId(step: AgentStepView): string | null {
    const tr = step.toolResult as Record<string, unknown> | null;
    return (tr?.['runId'] as string) ?? null;
  }
  protected isToolError(step: AgentStepView): boolean {
    if (step.type === 'TOOL_RESULT') {
      if (!step.toolResult) return true;
      const tr = step.toolResult as Record<string, unknown>;
      return typeof tr['error'] === 'string' && (tr['error'] as string).length > 0;
    }
    return step.policyDecision === 'DENY';
  }
  protected submitAnswer(): void {
    const session = this.selectedSession();
    const text = this.answerText().trim();
    if (!session || !text) return;
    this.store.dispatch(AgentSessionActions.answerQuestion({ sessionId: session.id, answer: text }));
    this.answerText.set('');
  }
  protected approveRun(runId: string): void {
    this.store.dispatch(FailureDetailActions.approveAgentRun({ failureId: this.failureId(), runId }));
  }
  protected rejectRun(runId: string): void {
    this.store.dispatch(
      FailureDetailActions.rejectAgentRun({
        failureId: this.failureId(),
        runId,
        reason: 'User rejected from chat',
      }),
    );
  }
  protected outcomeColor(outcome: string | null): string {
    if (!outcome) return 'var(--muted)';
    if (outcome === 'RESOLVED_VERIFIED' || outcome === 'NO_ACTION_NEEDED') return 'var(--success)';
    if (outcome === 'HANDED_OFF') return 'var(--warning)';
    return 'var(--danger)';
  }
}
