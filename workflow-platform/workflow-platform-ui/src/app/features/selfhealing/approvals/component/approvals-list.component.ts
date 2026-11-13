import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { normalizeApiError } from '../../../../core/http/http-error.util';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import type { OperationStatus } from '../../../../share/state/operation-status';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import type { AgentSession, AgentStepView } from '../../models';
import { AgentSessionService } from '../../services/agent-session.service';
import { RemediationService } from '../../services/remediation.service';

interface ApprovalPlanContext {
  readonly version: number;
  readonly totalSteps: number;
  readonly doneCount: number;
  readonly currentStepNumber: number;
  readonly currentStepDescription: string | null;
  readonly remainingStepDescriptions: readonly string[];
}

interface ApprovalItem {
  readonly sessionId: string;
  readonly failureId: string;
  readonly runId: string;
  readonly toolName: string;
  readonly rationale: string | null;
  readonly riskTier: string | null;
  readonly createdAt: string;
  readonly planContext: ApprovalPlanContext | null;
}

interface HumanItem {
  readonly sessionId: string;
  readonly failureId: string;
  readonly question: string;
  readonly createdAt: string;
}

@Component({
  selector: 'app-approvals-list',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe, DateRelativePipe],
  templateUrl: './approvals-list.component.html',
  styleUrl: './approvals-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ApprovalsListComponent implements OnInit {
  private readonly agentApi = inject(AgentSessionService);
  private readonly remediationApi = inject(RemediationService);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly status = signal<OperationStatus>('idle');
  protected readonly error = signal<string | null>(null);

  protected readonly approvals = signal<readonly ApprovalItem[]>([]);
  protected readonly humans = signal<readonly HumanItem[]>([]);

  protected readonly total = computed(() => this.approvals().length + this.humans().length);

  protected readonly busyRunIds = signal<ReadonlySet<string>>(new Set());
  protected readonly rejectingRunId = signal<string | null>(null);
  protected readonly rejectReason = signal('');
  protected readonly answeringSessionId = signal<string | null>(null);
  protected readonly answerText = signal('');

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.error.set(null);

    this.agentApi
      .listPending()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          const sessions = res.data ?? [];
          const approvals: ApprovalItem[] = [];
          const humans: HumanItem[] = [];

          for (const s of sessions) {
            if (s.status === 'WAITING_APPROVAL') {
              const a = extractApproval(s);
              if (a) approvals.push(a);
            } else if (s.status === 'WAITING_HUMAN') {
              const h = extractHuman(s);
              if (h) humans.push(h);
            }
          }

          this.approvals.set(approvals);
          this.humans.set(humans);
          this.status.set('succeeded');
        },
        error: (err) => {
          this.status.set('failed');
          this.error.set(normalizeApiError(err).message ?? 'Không tải được danh sách');
        },
      });
  }

  protected isBusy(runId: string): boolean {
    return this.busyRunIds().has(runId);
  }

  protected onApprove(item: ApprovalItem): void {
    if (this.isBusy(item.runId)) return;
    this.markBusy(item.runId, true);

    this.remediationApi
      .approveRun(item.runId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.toast.success('Đã duyệt hành động');
          this.markBusy(item.runId, false);
          this.load();
        },
        error: (err) => {
          this.toast.error(normalizeApiError(err).message ?? 'Không thể duyệt');
          this.markBusy(item.runId, false);
        },
      });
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

    this.markBusy(runId, true);
    this.remediationApi
      .rejectRun(runId, reason)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.toast.success('Đã từ chối hành động');
          this.markBusy(runId, false);
          this.cancelReject();
          this.load();
        },
        error: (err) => {
          this.toast.error(normalizeApiError(err).message ?? 'Không thể từ chối');
          this.markBusy(runId, false);
        },
      });
  }

  protected startAnswer(sessionId: string): void {
    this.answeringSessionId.set(sessionId);
    this.answerText.set('');
  }

  protected cancelAnswer(): void {
    this.answeringSessionId.set(null);
    this.answerText.set('');
  }

  protected submitAnswer(sessionId: string): void {
    const answer = this.answerText().trim();
    if (!answer) {
      this.toast.warning('Vui lòng nhập câu trả lời');
      return;
    }

    this.agentApi
      .answer(sessionId, answer)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.toast.success('Đã gửi câu trả lời');
          this.cancelAnswer();
          this.load();
        },
        error: (err) => {
          this.toast.error(normalizeApiError(err).message ?? 'Không gửi được');
        },
      });
  }

  private markBusy(runId: string, busy: boolean): void {
    this.busyRunIds.update((set) => {
      const next = new Set(set);
      if (busy) next.add(runId);
      else next.delete(runId);
      return next;
    });
  }
}

// ─────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────

function extractApproval(s: AgentSession): ApprovalItem | null {
  for (let i = s.steps.length - 1; i >= 0; i--) {
    const step = s.steps[i];
    if (step.type !== 'TOOL_RESULT' || !step.toolResult) continue;

    const tr = step.toolResult as Record<string, unknown>;
    if (tr['status'] === 'awaiting_approval' && typeof tr['runId'] === 'string') {
      const rationale = findRationaleFor(s.steps, i, step.toolName);
      const planContext = extractPlanContext(s.steps, i);
      return {
        sessionId: s.id,
        failureId: s.failureId,
        runId: tr['runId'] as string,
        toolName: step.toolName ?? 'unknown',
        rationale,
        riskTier: step.riskTier,
        createdAt: s.createdAt,
        planContext,
      };
    }
  }
  return null;
}

function extractHuman(s: AgentSession): HumanItem | null {
  const notes = s.steps.filter((x) => x.type === 'SYSTEM_NOTE' && x.content?.startsWith('[ASK_HUMAN]'));
  if (notes.length === 0) return null;

  const raw = notes[notes.length - 1].content ?? '';
  return {
    sessionId: s.id,
    failureId: s.failureId,
    question: raw.replace('[ASK_HUMAN]', '').trim(),
    createdAt: s.createdAt,
  };
}

function findRationaleFor(
  steps: readonly AgentStepView[],
  resultIndex: number,
  toolName: string | null,
): string | null {
  for (let j = resultIndex - 1; j >= 0; j--) {
    const st = steps[j];
    if (st.type !== 'TOOL_CALL' || st.toolName !== toolName) continue;
    const args = st.toolArgs as Record<string, unknown> | null;
    if (args && typeof args['rationale'] === 'string') return args['rationale'];
    return null;
  }
  return null;
}
function extractPlanContext(steps: readonly AgentStepView[], currentIndex: number): ApprovalPlanContext | null {
  let makePlanIndex = -1;
  let plannedSteps: Array<{ description: string }> = [];
  let version = 1;

  for (let i = currentIndex - 1; i >= 0; i--) {
    const st = steps[i];
    if (st.type !== 'TOOL_RESULT' || st.toolName !== 'make_plan') continue;
    const result = st.toolResult as Record<string, unknown> | null;
    if (result?.['status'] !== 'plan_created') continue;

    const args = st.toolArgs as Record<string, unknown> | null;
    const raw = args?.['steps'];
    if (!Array.isArray(raw)) continue;

    makePlanIndex = i;
    plannedSteps = raw
      .filter((s): s is Record<string, unknown> => !!s && typeof s === 'object')
      .map((s) => ({ description: typeof s['description'] === 'string' ? s['description'] : '' }));
    version = typeof result?.['version'] === 'number' ? result['version'] : 1;
    break;
  }

  if (makePlanIndex < 0 || plannedSteps.length === 0) return null;

  const doneIndexes = new Set<number>();
  for (let i = makePlanIndex + 1; i < currentIndex; i++) {
    const st = steps[i];
    if (st.type !== 'TOOL_RESULT' || st.toolName !== 'update_plan_step') continue;
    const args = st.toolArgs as Record<string, unknown> | null;
    const result = st.toolResult as Record<string, unknown> | null;
    if (result?.['status'] !== 'step_updated') continue;
    const idx = typeof args?.['stepIndex'] === 'number' ? args['stepIndex'] : -1;
    const status = typeof args?.['status'] === 'string' ? args['status'] : '';
    if (idx >= 0 && (status === 'DONE' || status === 'SKIPPED')) {
      doneIndexes.add(idx);
    }
  }

  const total = plannedSteps.length;
  const done = doneIndexes.size;
  const currentIdx = Math.min(done, total - 1);
  const currentStepDescription = plannedSteps[currentIdx]?.description ?? null;
  const remainingStepDescriptions = plannedSteps
    .slice(done + 1)
    .map((s) => s.description)
    .filter((s) => s.length > 0);

  return {
    version,
    totalSteps: total,
    doneCount: done,
    currentStepNumber: currentIdx + 1,
    currentStepDescription,
    remainingStepDescriptions,
  };
}
