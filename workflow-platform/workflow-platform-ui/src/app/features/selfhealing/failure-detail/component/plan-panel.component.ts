import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';

import type { AgentPlan, AgentPlanStep } from '../../models';

const TOOL_LABELS: Record<string, string> = {
  retry_incident: 'Thử lại sự cố',
  update_variable: 'Cập nhật biến',
  terminate_instance: 'Kết thúc instance',
  move_token: 'Di chuyển token',
  call_webhook: 'Gọi webhook',
  execute_action: 'Thực hiện hành động',
  check_success_criteria: 'Kiểm tra tiêu chí',
  read_evidence: 'Đọc bằng chứng',
  inspect_instance: 'Xem instance',
  query_jobs: 'Truy vấn job',
  inspect_worker: 'Xem worker',
  query_baseline: 'Xem baseline',
  list_recent_changes: 'Xem thay đổi gần đây',
  search_similar_cases: 'Tìm ca tương tự',
  run_analyzer: 'Chạy phân tích',
  make_plan: 'Lập kế hoạch',
  update_plan_step: 'Cập nhật bước',
  abandon_plan: 'Huỷ kế hoạch',
  wait_and_check: 'Chờ và kiểm tra',
  ask_human: 'Hỏi người vận hành',
  write_note: 'Ghi chú',
  finish: 'Kết thúc',
};

@Component({
  selector: 'app-plan-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="plan-panel">
      <header class="plan-panel__head">
        <div class="plan-panel__title-block">
          <h3 class="plan-panel__title">Kế hoạch v{{ plan().version }}</h3>
          <span class="status-pill" [class]="statusClass()">
            <span class="status-pill__dot" aria-hidden="true"></span>
            {{ statusLabel() }}
          </span>
        </div>
        <button type="button" class="plan-panel__close" aria-label="Đóng" (click)="close.emit()">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </header>

      @if (plan().rationale) {
        <div class="plan-panel__rationale">
          <span class="plan-panel__label">Lý do</span>
          <p class="plan-panel__rationale-text">{{ plan().rationale }}</p>
        </div>
      }

      <div class="plan-panel__progress">
        <div class="progress-bar">
          <div class="progress-bar__fill" [style.width.%]="progressPercent()"></div>
        </div>
        <span class="progress-bar__text">
          {{ progress().done }}/{{ progress().total }} bước
          @if (progress().failed > 0) {
            · {{ progress().failed }} thất bại
          }
        </span>
      </div>

      <ol class="plan-steps">
        @for (step of plan().steps; track step.index) {
          <li class="plan-step" [attr.data-status]="step.status">
            <div class="plan-step__head">
              <span class="plan-step__icon" [attr.data-status]="step.status" aria-hidden="true">
                @switch (step.status) {
                  @case ('DONE') {
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="9" />
                      <path d="M8 12l3 3 5-5" />
                    </svg>
                  }
                  @case ('IN_PROGRESS') {
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                      <circle cx="12" cy="12" r="9" />
                      <path d="M12 7v5l3 2" />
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
                    </svg>
                  }
                }
              </span>
              <span class="plan-step__num">{{ step.index + 1 }}</span>
              <span class="plan-step__desc">{{ step.description }}</span>
            </div>

            @if (step.expectedTool) {
              <span class="plan-step__tool">{{ toolLabel(step.expectedTool) }}</span>
            }

            @if (step.outcome) {
              <span class="plan-step__outcome">{{ step.outcome }}</span>
            }

            @if (step.evidenceRefs.length > 0) {
              <span class="plan-step__refs">
                @for (ref of step.evidenceRefs; track ref) {
                  <span class="evidence-chip">{{ ref }}</span>
                }
              </span>
            }
          </li>
        }
      </ol>
    </section>
  `,
  styles: [
    `
      :host {
        display: block;
        height: 100%;
        min-height: 0;
      }

      .plan-panel {
        display: flex;
        flex-direction: column;
        height: 100%;
        min-height: 0;
        overflow: hidden;
        background: var(--surface);
        border-left: 1px solid var(--line);
      }

      .plan-panel__head {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: 8px;
        padding: 14px 16px;
        border-bottom: 1px solid var(--line);
        flex-shrink: 0;
      }
      .plan-panel__title-block {
        display: flex;
        align-items: center;
        gap: 10px;
        flex-wrap: wrap;
        min-width: 0;
      }
      .plan-panel__title {
        margin: 0;
        font-family: var(--font-sans);
        font-size: 13px;
        font-weight: 500;
        color: var(--ink);
      }

      .status-pill {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        padding: 0;
        background: transparent;
        font-size: 11px;
        font-weight: 500;
        line-height: 1.4;
        white-space: nowrap;
      }
      .status-pill__dot {
        width: 5px;
        height: 5px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }
      .status-pill--active {
        color: var(--ink-strong);
      }
      .status-pill--completed {
        color: var(--success);
      }
      .status-pill--abandoned {
        color: var(--warning);
      }

      .plan-panel__close {
        display: grid;
        place-items: center;
        width: 24px;
        height: 24px;
        border: 0;
        border-radius: 7px;
        background: transparent;
        color: var(--muted);
        cursor: pointer;
        flex-shrink: 0;
        transition:
          background var(--duration) var(--easing),
          color var(--duration) var(--easing);
      }
      .plan-panel__close svg {
        width: 14px;
        height: 14px;
      }
      .plan-panel__close:hover {
        background: var(--surface-hover);
        color: var(--ink);
      }
      .plan-panel__close:focus-visible {
        outline: 2px solid var(--accent-ink);
        outline-offset: 2px;
      }

      .plan-panel__rationale {
        padding: 12px 16px;
        border-bottom: 1px solid var(--line-soft);
        flex-shrink: 0;
      }
      .plan-panel__label {
        display: block;
        margin-bottom: 4px;
        font-size: 11px;
        font-weight: 500;
        color: var(--muted);
      }
      .plan-panel__rationale-text {
        margin: 0;
        font-size: 12px;
        line-height: 1.7;
        color: var(--ink);
        white-space: pre-wrap;
      }

      .plan-panel__progress {
        padding: 12px 16px;
        border-bottom: 1px solid var(--line-soft);
        display: flex;
        flex-direction: column;
        gap: 6px;
        flex-shrink: 0;
      }
      .progress-bar {
        height: 3px;
        background: var(--line-soft);
        border-radius: 999px;
        overflow: hidden;
      }
      .progress-bar__fill {
        height: 100%;
        background: var(--ink-strong);
        transition: width 200ms var(--easing);
      }
      .progress-bar__text {
        font-size: 11px;
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }

      .plan-steps {
        flex: 1 1 0;
        min-height: 0;
        overflow-y: auto;
        list-style: none;
        margin: 0;
        padding: 10px 12px;
        display: flex;
        flex-direction: column;
        gap: 6px;
      }

      .plan-step {
        display: flex;
        flex-direction: column;
        gap: 3px;
        padding: 8px 10px;
        border: 1px solid transparent;
        border-radius: 7px;
        transition: background var(--duration) var(--easing);
      }
      .plan-step[data-status='IN_PROGRESS'] {
        background: var(--surface-soft);
        border-color: var(--line);
      }

      .plan-step__head {
        display: flex;
        align-items: flex-start;
        gap: 6px;
        min-width: 0;
      }
      .plan-step__icon {
        flex-shrink: 0;
        display: inline-flex;
        color: var(--muted);
      }
      .plan-step__icon svg {
        width: 14px;
        height: 14px;
      }
      .plan-step__icon[data-status='DONE'] {
        color: var(--success);
      }
      .plan-step__icon[data-status='IN_PROGRESS'] {
        color: var(--accent-ink);
      }
      .plan-step__icon[data-status='FAILED'] {
        color: var(--danger);
      }
      .plan-step__icon[data-status='SKIPPED'] {
        color: var(--muted);
      }
      .plan-step__num {
        flex-shrink: 0;
        min-width: 14px;
        font-size: 11px;
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }
      .plan-step__desc {
        font-size: 12px;
        font-weight: 400;
        line-height: 1.5;
        color: var(--ink);
        word-break: break-word;
      }
      .plan-step[data-status='IN_PROGRESS'] .plan-step__desc {
        font-weight: 500;
      }
      .plan-step[data-status='SKIPPED'] .plan-step__desc {
        color: var(--muted);
        text-decoration: line-through;
      }

      .plan-step__tool {
        padding-left: 34px;
        font-size: 11px;
        color: var(--muted);
      }
      .plan-step__outcome {
        padding-left: 34px;
        font-size: 11px;
        line-height: 1.5;
        color: var(--ink);
      }
      .plan-step__refs {
        display: flex;
        flex-wrap: wrap;
        gap: 4px;
        padding-left: 34px;
      }
      .evidence-chip {
        padding: 1px 6px;
        border-radius: 4px;
        background: var(--surface-soft);
        border: 1px solid var(--line);
        font-size: 10px;
        font-weight: 500;
        color: var(--muted);
        font-variant-numeric: tabular-nums;
      }
    `,
  ],
})
export class PlanPanelComponent {
  readonly plan = input.required<AgentPlan>();
  readonly close = output<void>();

  protected readonly progress = computed(() => {
    const steps = this.plan().steps;
    return {
      total: steps.length,
      done: steps.filter((s) => s.status === 'DONE' || s.status === 'SKIPPED').length,
      failed: steps.filter((s) => s.status === 'FAILED').length,
    };
  });

  protected readonly progressPercent = computed(() => {
    const p = this.progress();
    return p.total === 0 ? 0 : Math.round((p.done / p.total) * 100);
  });

  protected statusClass(): string {
    switch (this.plan().status) {
      case 'COMPLETED':
        return 'status-pill--completed';
      case 'ABANDONED':
        return 'status-pill--abandoned';
      case 'ACTIVE':
      default:
        return 'status-pill--active';
    }
  }

  protected statusLabel(): string {
    switch (this.plan().status) {
      case 'COMPLETED':
        return 'Hoàn thành';
      case 'ABANDONED':
        return 'Đã huỷ';
      case 'ACTIVE':
      default:
        return 'Đang thực hiện';
    }
  }

  protected toolLabel(toolName: string): string {
    return TOOL_LABELS[toolName] ?? toolName;
  }
}
