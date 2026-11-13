import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import type { AgentStepView } from '../../models';

const TOOL_LABELS: Record<string, string> = {
  retry_incident: 'Thử lại sự cố',
  update_variable: 'Cập nhật biến',
  terminate_instance: 'Kết thúc instance',
  move_token: 'Di chuyển token',
  call_webhook: 'Gọi webhook',
  check_success_criteria: 'Kiểm tra tiêu chí',
  read_evidence: 'Đọc bằng chứng',
  inspect_instance: 'Xem instance',
  finish: 'Kết thúc',
};

type PlanKind = 'make' | 'update' | 'abandon';
type PlanTone = 'info' | 'success' | 'danger' | 'warning' | 'muted';

@Component({
  selector: 'app-plan-bubble',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chat-row chat-row--right">
      <div class="bubble bubble--plan" [attr.data-tone]="tone()">
        @switch (kind()) {
          @case ('make') {
            @if (hasError()) {
              <div class="plan-head">
                <span class="plan-head__icon" data-tone="danger" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="9" />
                    <path d="M12 8v5M12 16v.5" />
                  </svg>
                </span>
                <span>Không lập được kế hoạch</span>
              </div>
              <p class="plan-error">{{ errorText() }}</p>
            } @else {
              <div class="plan-head">
                <span class="plan-head__icon" data-tone="info" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2" />
                    <rect x="9" y="3" width="6" height="4" rx="1" />
                    <path d="M9 12h6M9 16h4" />
                  </svg>
                </span>
                <span>Đã lập kế hoạch {{ plannedSteps().length }} bước (v{{ planVersion() }})</span>
              </div>
              @if (rationale()) {
                <p class="plan-rationale">{{ rationale() }}</p>
              }
              <ol class="plan-mini-list">
                @for (s of plannedSteps(); track $index) {
                  <li>
                    <span class="mini-num">{{ $index + 1 }}.</span>
                    <span class="mini-desc">{{ s.description }}</span>
                    @if (s.expectedTool) {
                      <span class="mini-tool">· {{ toolLabel(s.expectedTool) }}</span>
                    }
                  </li>
                }
              </ol>
            }
          }

          @case ('update') {
            @if (hasError()) {
              <div class="plan-head">
                <span class="plan-head__icon" data-tone="danger" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="9" />
                    <path d="M12 8v5M12 16v.5" />
                  </svg>
                </span>
                <span>Cập nhật bước thất bại</span>
              </div>
              <p class="plan-error">{{ errorText() }}</p>
            } @else {
              <div class="plan-head">
                <span class="plan-head__icon" [attr.data-tone]="updateTone()" aria-hidden="true">
                  @switch (updateStatus()) {
                    @case ('DONE') {
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="9" />
                        <path d="M8 12l3 3 5-5" />
                      </svg>
                    }
                    @case ('FAILED') {
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="9" />
                        <path d="M15 9l-6 6M9 9l6 6" />
                      </svg>
                    }
                    @case ('SKIPPED') {
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="9" />
                        <path d="M8 12h8" />
                      </svg>
                    }
                    @default {
                      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <circle cx="12" cy="12" r="9" />
                        <path d="M12 7v5l3 2" />
                      </svg>
                    }
                  }
                </span>
                <span>
                  Bước {{ stepNumber() }}{{ totalSuffix() }} {{ updateVerb() }}
                  @if (stepDescription()) {
                    : {{ stepDescription() }}
                  }
                </span>
              </div>
              @if (outcome()) {
                <p class="plan-outcome">{{ outcome() }}</p>
              }
            }
          }

          @case ('abandon') {
            @if (hasError()) {
              <div class="plan-head">
                <span class="plan-head__icon" data-tone="danger" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <circle cx="12" cy="12" r="9" />
                    <path d="M12 8v5M12 16v.5" />
                  </svg>
                </span>
                <span>Không huỷ được kế hoạch</span>
              </div>
              <p class="plan-error">{{ errorText() }}</p>
            } @else {
              <div class="plan-head">
                <span class="plan-head__icon" data-tone="warning" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M12 9v3.5M12 16v.5" />
                    <path
                      d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" />
                  </svg>
                </span>
                <span>Đã huỷ kế hoạch</span>
              </div>
              @if (abandonReason()) {
                <p class="plan-outcome">Lý do: {{ abandonReason() }}</p>
              }
            }
          }
        }
      </div>

      <div class="avatar" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <rect x="3" y="11" width="18" height="10" rx="2" />
          <circle cx="12" cy="5" r="2" />
          <path d="M12 7v4" />
          <path d="M8 16v.5M16 16v.5" />
        </svg>
      </div>
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .chat-row {
        display: flex;
        align-items: flex-end;
        gap: 8px;
        max-width: 78%;
        align-self: flex-end;
        flex-direction: row;
      }

      .avatar {
        width: 32px;
        height: 32px;
        border-radius: 7px;
        display: grid;
        place-items: center;
        flex-shrink: 0;
        background: var(--ink-strong);
        color: #ffffff;
      }
      .avatar svg {
        width: 18px;
        height: 18px;
      }

      .bubble {
        min-width: 0;
        max-width: 100%;
        padding: 10px 14px;
        font-size: 13px;
        line-height: 1.55;
        word-wrap: break-word;
        overflow-wrap: anywhere;
        background: var(--surface-soft);
        border: 1px solid var(--line);
        border-left: 3px solid var(--ink-strong);
        border-radius: 12px 0 12px 12px;
        color: var(--ink);
      }
      .bubble--plan[data-tone='success'] {
        border-left-color: var(--success);
      }
      .bubble--plan[data-tone='danger'] {
        border-left-color: var(--danger);
      }
      .bubble--plan[data-tone='warning'] {
        border-left-color: var(--warning);
      }
      .bubble--plan[data-tone='info'] {
        border-left-color: var(--ink-strong);
      }

      .plan-head {
        display: flex;
        align-items: center;
        gap: 6px;
        font-weight: 500;
        font-size: 13px;
        color: var(--ink);
      }
      .plan-head__icon {
        flex-shrink: 0;
        display: inline-flex;
        color: var(--ink-strong);
      }
      .plan-head__icon svg {
        width: 14px;
        height: 14px;
      }
      .plan-head__icon[data-tone='success'] {
        color: var(--success);
      }
      .plan-head__icon[data-tone='danger'] {
        color: var(--danger);
      }
      .plan-head__icon[data-tone='warning'] {
        color: var(--warning);
      }
      .plan-head__icon[data-tone='info'] {
        color: var(--ink-strong);
      }
      .plan-head__icon[data-tone='muted'] {
        color: var(--muted);
      }

      .plan-rationale {
        margin: 6px 0 8px;
        font-size: 12px;
        line-height: 1.7;
        color: var(--muted);
      }

      .plan-mini-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 3px;
        font-size: 12px;
      }
      .plan-mini-list li {
        display: flex;
        align-items: baseline;
        gap: 4px;
        color: var(--ink);
      }
      .mini-num {
        flex-shrink: 0;
        font-size: 11px;
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }
      .mini-desc {
        flex: 1 1 auto;
        min-width: 0;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .mini-tool {
        flex-shrink: 0;
        font-size: 10px;
        color: var(--muted);
      }

      .plan-outcome {
        margin: 4px 0 0;
        font-size: 12px;
        line-height: 1.5;
        color: var(--ink);
      }

      .plan-error {
        margin: 6px 0 0;
        font-size: 12px;
        line-height: 1.5;
        color: var(--danger);
      }
    `,
  ],
})
export class PlanBubbleComponent {
  readonly step = input.required<AgentStepView>();
  readonly allSteps = input.required<readonly AgentStepView[]>();
  readonly stepIndex = input.required<number>();

  protected readonly kind = computed<PlanKind>(() => {
    const name = this.step().toolName;
    if (name === 'make_plan') return 'make';
    if (name === 'update_plan_step') return 'update';
    return 'abandon';
  });

  protected readonly hasError = computed(() => {
    const result = this.step().toolResult as Record<string, unknown> | null;
    return typeof result?.['error'] === 'string' && (result['error'] as string).length > 0;
  });

  protected readonly errorText = computed(() => {
    const result = this.step().toolResult as Record<string, unknown> | null;
    return typeof result?.['error'] === 'string' ? result['error'] : '';
  });

  protected readonly rationale = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    return typeof args?.['rationale'] === 'string' ? args['rationale'] : '';
  });

  protected readonly plannedSteps = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    const raw = args?.['steps'];
    if (!Array.isArray(raw)) return [];
    return raw
      .filter((s): s is Record<string, unknown> => !!s && typeof s === 'object')
      .map((s) => ({
        description: typeof s['description'] === 'string' ? s['description'] : '',
        expectedTool: typeof s['expectedTool'] === 'string' ? s['expectedTool'] : null,
      }));
  });

  protected readonly planVersion = computed(() => {
    const result = this.step().toolResult as Record<string, unknown> | null;
    return typeof result?.['version'] === 'number' ? result['version'] : 1;
  });

  protected readonly updateStepIndex = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    return typeof args?.['stepIndex'] === 'number' ? args['stepIndex'] : -1;
  });

  protected readonly stepNumber = computed(() => this.updateStepIndex() + 1);

  protected readonly updateStatus = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    return typeof args?.['status'] === 'string' ? args['status'] : '';
  });

  protected readonly updateTone = computed<PlanTone>(() => {
    switch (this.updateStatus()) {
      case 'DONE':
        return 'success';
      case 'FAILED':
        return 'danger';
      case 'SKIPPED':
        return 'muted';
      case 'IN_PROGRESS':
      default:
        return 'info';
    }
  });

  protected readonly outcome = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    return typeof args?.['outcome'] === 'string' ? args['outcome'] : null;
  });

  protected readonly abandonReason = computed(() => {
    const args = this.step().toolArgs as Record<string, unknown> | null;
    return typeof args?.['reason'] === 'string' ? args['reason'] : null;
  });

  protected readonly tone = computed<PlanTone>(() => {
    if (this.hasError()) return 'danger';
    if (this.kind() === 'abandon') return 'warning';
    if (this.kind() === 'update') return this.updateTone();
    return 'info';
  });

  protected readonly updateVerb = computed(() => {
    switch (this.updateStatus()) {
      case 'DONE':
        return 'hoàn thành';
      case 'FAILED':
        return 'thất bại';
      case 'SKIPPED':
        return 'bỏ qua';
      case 'IN_PROGRESS':
        return 'bắt đầu';
      default:
        return 'cập nhật';
    }
  });

  protected readonly totalSuffix = computed(() => {
    const total = this.totalSteps();
    return total > 0 ? `/${total}` : '';
  });

  private readonly totalSteps = computed(() => {
    const currentIdx = this.stepIndex();
    const all = this.allSteps();
    for (let i = currentIdx - 1; i >= 0; i--) {
      const st = all[i];
      if (st.toolName !== 'make_plan' || st.type !== 'TOOL_RESULT') continue;
      const args = st.toolArgs as Record<string, unknown> | null;
      const raw = args?.['steps'];
      if (Array.isArray(raw)) return raw.length;
    }
    return 0;
  });

  protected readonly stepDescription = computed(() => {
    const idx = this.updateStepIndex();
    if (idx < 0) return '';
    const currentIdx = this.stepIndex();
    const all = this.allSteps();
    for (let i = currentIdx - 1; i >= 0; i--) {
      const st = all[i];
      if (st.toolName !== 'make_plan' || st.type !== 'TOOL_RESULT') continue;
      const args = st.toolArgs as Record<string, unknown> | null;
      const raw = args?.['steps'];
      if (Array.isArray(raw)) {
        const step = raw[idx];
        if (step && typeof step === 'object' && typeof (step as Record<string, unknown>)['description'] === 'string') {
          return (step as Record<string, unknown>)['description'] as string;
        }
      }
    }
    return '';
  });

  protected toolLabel(toolName: string): string {
    return TOOL_LABELS[toolName] ?? toolName;
  }
}
