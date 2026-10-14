import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { ElementHistoryItem, ProcessInstanceDetailResponse } from '../../../models';
import { ProcessInstanceDetailState } from '../../types/process-instance-detail.state';

interface StoryStep {
  readonly elementId: string;
  readonly elementName: string;
  readonly elementType: string;
  readonly state: 'pending' | 'running' | 'completed' | 'terminated';
  readonly serviceName: string | null;
  readonly workerInstanceId: string | null;
  readonly workerVersion: string | null;
  readonly durationMs: number | null;
  readonly enteredAt: string | null;
  readonly exitedAt: string | null;
  readonly outputVariables: Record<string, unknown> | null;
  readonly errorMessage: string | null;
}

@Component({
  selector: 'app-story-tab',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './story-tab.component.html',
  styleUrl: './story-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StoryTabComponent {
  private readonly store = inject(Store<{ processInstanceDetail: ProcessInstanceDetailState }>);

  readonly detail = input.required<ProcessInstanceDetailResponse>();
  readonly elementHistory = input<readonly ElementHistoryItem[]>([]);

  private readonly state = this.store.selectSignal((s) => s.processInstanceDetail);

  /** Các element đang active — từ store */
  private readonly activeElementIds = computed<Set<string>>(
    () => this.state()?.realtime?.activeElementIds ?? new Set<string>(),
  );

  private readonly completedElementIds = computed<Set<string>>(
    () => this.state()?.realtime?.completedElementIds ?? new Set<string>(),
  );

  private readonly terminatedElementIds = computed<Set<string>>(
    () => this.state()?.realtime?.terminatedElementIds ?? new Set<string>(),
  );
  private readonly recentJobs = computed(() => this.state()?.realtime?.recentJobs ?? new Map());

  /**
   * Build story steps từ 3 nguồn:
   *  1. detail.activeElements (đang chạy)
   *  2. elementHistory (đã xong)
   *  3. realtime patches (state mới nhất)
   *
   * Sort theo enteredAt ASC.
   */
  protected readonly steps = computed<StoryStep[]>(() => {
    const d = this.detail();
    const history = this.elementHistory();

    const active = new Set<string>(this.activeElementIds());
    const completed = new Set<string>(this.completedElementIds());
    const terminated = new Set<string>(this.terminatedElementIds());
    const jobs = this.recentJobs();

    const instanceEnded = d.status === 'completed' || d.status === 'terminated';
    const finalState: StoryStep['state'] = d.status === 'terminated' ? 'terminated' : 'completed';

    const byId = new Map<string, StoryStep>();

    // 1. Historical elements
    for (const h of history) {
      if (!h.elementId) continue;
      if (h.elementType === 'SEQUENCE_FLOW') continue; // ← bỏ connector

      const jobEvent = h.relatedJob?.zeebeJobKey != null ? jobs.get(String(h.relatedJob.zeebeJobKey)) : null;

      const resolvedState: StoryStep['state'] =
        instanceEnded && h.state === 'active' ? finalState : this.resolveState(h, active, completed, terminated);

      byId.set(h.elementId, {
        elementId: h.elementId,
        elementName: h.elementName || h.elementId,
        elementType: h.elementType || 'unknown',
        state: resolvedState,
        serviceName: h.assigneeServiceName ?? jobEvent?.workerServiceName ?? null,
        workerInstanceId: h.workerInstanceId ?? jobEvent?.workerInstanceId ?? null,
        workerVersion: (h as any).workerVersion ?? null,
        durationMs: jobEvent?.durationMs ?? h.durationMs ?? null,
        enteredAt: h.enteredAt ?? null,
        exitedAt: h.exitedAt ?? null,
        outputVariables: h.outputVariables ?? null,
        errorMessage: jobEvent?.errorMessage ?? h.relatedJob?.errorMessage ?? null,
      });
    }

    // 2. Currently active elements (chưa có trong history)
    for (const el of d.activeElements ?? []) {
      if (!el.elementId || byId.has(el.elementId)) continue;
      if (el.elementType === 'SEQUENCE_FLOW') continue; // ← bỏ connector

      byId.set(el.elementId, {
        elementId: el.elementId,
        elementName: el.elementName || el.elementId,
        elementType: el.elementType || 'unknown',
        state: instanceEnded ? finalState : 'running',
        serviceName: null,
        workerInstanceId: null,
        workerVersion: null,
        durationMs: null,
        enteredAt: el.enteredAt ?? null,
        exitedAt: null,
        outputVariables: null,
        errorMessage: null,
      });
    }

    // 3. Apply realtime state — chỉ khi instance chưa kết thúc, tránh override finalState
    if (!instanceEnded) {
      for (const [id, step] of byId) {
        if (active.has(id)) {
          byId.set(id, { ...step, state: 'running' });
        } else if (completed.has(id)) {
          byId.set(id, { ...step, state: 'completed' });
        } else if (terminated.has(id)) {
          byId.set(id, { ...step, state: 'terminated' });
        }
      }
    }

    return Array.from(byId.values()).sort((a, b) => {
      const ta = a.enteredAt ? new Date(a.enteredAt).getTime() : 0;
      const tb = b.enteredAt ? new Date(b.enteredAt).getTime() : 0;
      return ta - tb;
    });
  });

  private resolveState(
    h: ElementHistoryItem,
    active: Set<string>,
    completed: Set<string>,
    terminated: Set<string>,
  ): StoryStep['state'] {
    const id = h.elementId;
    if (active.has(id)) return 'running';
    if (terminated.has(id)) return 'terminated';
    if (completed.has(id)) return 'completed';
    if (h.state === 'active') return 'running';
    if (h.state === 'completed') return 'completed';
    if (h.state === 'terminated') return 'terminated';
    return 'pending';
  }

  // ==== Format helpers ====

  protected formatDuration(ms: number | null): string {
    if (ms == null) return '—';
    if (ms < 1000) return `${ms} ms`;
    if (ms < 60_000) return `${(ms / 1000).toFixed(2)} s`;
    return `${(ms / 60_000).toFixed(1)} min`;
  }

  protected formatVariablePreview(value: unknown): string {
    if (value == null) return '—';
    if (Array.isArray(value)) return `[${value.length} mục]`;
    if (typeof value === 'object') {
      const keys = Object.keys(value as object);
      if (keys.length <= 3) return keys.join(', ');
      return `${keys.length} trường`;
    }
    const s = String(value);
    return s.length > 60 ? s.slice(0, 60) + '…' : s;
  }

  protected previewEntries(vars: Record<string, unknown> | null): Array<{ key: string; value: string }> {
    if (!vars) return [];
    return Object.entries(vars)
      .slice(0, 5)
      .map(([key, value]) => ({
        key,
        value: this.formatVariablePreview(value),
      }));
  }
}
