import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

import type { DryRunResult } from '../../models';

@Component({
  selector: 'app-dry-run-preview-modal',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-overlay" (click)="onClose()">
      <div class="modal" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <div>
            <h2 class="modal__title">{{ 'selfhealing.approval.dryRunTitle' | translate }}</h2>
            <p class="modal__subtitle">{{ 'selfhealing.approval.dryRunSubtitle' | translate }}</p>
          </div>
          <button type="button" class="modal__close" (click)="onClose()" aria-label="Đóng">×</button>
        </header>

        <div class="modal__body">
          @if (errorMessage()) {
            <div class="error-banner">{{ errorMessage() }}</div>
          }

          @if (loading()) {
            <div class="loading-state">
              <div class="spinner"></div>
              <span>{{ 'common.status.loading' | translate }}</span>
            </div>
          } @else if (result(); as r) {
            <div class="stat-row">
              <div class="stat">
                <span class="stat__label">{{ 'selfhealing.approval.dryRunTargets' | translate }}</span>
                <span class="stat__value">{{ r.targetInstanceIds.length }}</span>
              </div>
            </div>

            @if (r.estimatedImpact) {
              <div class="block">
                <h3 class="block__label">{{ 'selfhealing.approval.dryRunImpact' | translate }}</h3>
                <p class="block__content">{{ r.estimatedImpact }}</p>
              </div>
            }

            @if (r.warning) {
              <div class="warning">{{ r.warning }}</div>
            }

            @if (hasParams()) {
              <div class="block">
                <h3 class="block__label">{{ 'selfhealing.approval.params' | translate }}</h3>
                <dl class="params">
                  @for (kv of params(); track kv.key) {
                    <div class="params__row">
                      <dt>{{ kv.key }}</dt>
                      <dd>
                        <code>{{ kv.value }}</code>
                      </dd>
                    </div>
                  }
                </dl>
              </div>
            }

            @if (r.targetInstanceIds.length > 0) {
              <div class="block">
                <h3 class="block__label">{{ 'selfhealing.approval.dryRunTargetList' | translate }}</h3>
                <ul class="id-list">
                  @for (id of r.targetInstanceIds.slice(0, 10); track id) {
                    <li>
                      <code>{{ id }}</code>
                    </li>
                  }
                  @if (r.targetInstanceIds.length > 10) {
                    <li class="more">+{{ r.targetInstanceIds.length - 10 }} more</li>
                  }
                </ul>
              </div>
            }
          } @else {
            <p class="empty">
              {{ 'selfhealing.approval.dryRunEmpty' | translate }}
            </p>
          }
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--secondary" (click)="onClose()">
            {{ 'common.actions.close' | translate }}
          </button>
          @if (!result() && !loading()) {
            <button type="button" class="btn btn--primary" (click)="onRun()">
              {{ 'selfhealing.approval.runDryRun' | translate }}
            </button>
          }
        </footer>
      </div>
    </div>
  `,
  styles: [
    `
      .modal-overlay {
        position: fixed;
        inset: 0;
        z-index: var(--z-modal);
        display: flex;
        align-items: center;
        justify-content: center;
        padding: var(--space-7);
        background: rgba(15, 23, 42, 0.5);
        backdrop-filter: blur(3px);
      }
      .modal {
        width: min(100%, 620px);
        max-height: calc(100dvh - 40px);
        overflow: hidden;
        display: flex;
        flex-direction: column;
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-modal);
      }
      .modal__header {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-6);
        padding: var(--space-7) var(--space-8);
        border-bottom: 1px solid var(--color-gray-100);
      }
      .modal__title {
        margin: 0 0 4px;
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .modal__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .modal__close {
        display: grid;
        place-items: center;
        width: 30px;
        height: 30px;
        padding: 0;
        border: 0;
        border-radius: var(--radius-sm);
        background: transparent;
        color: var(--color-gray-500);
        font-size: 22px;
        cursor: pointer;
      }
      .modal__close:hover {
        background: var(--color-gray-100);
      }
      .modal__body {
        padding: var(--space-7) var(--space-8);
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        overflow-y: auto;
        flex: 1 1 auto;
        min-height: 0;
      }
      .modal__footer {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        padding: var(--space-5) var(--space-8);
        border-top: 1px solid var(--color-gray-100);
      }
      .error-banner {
        padding: var(--space-4) var(--space-5);
        background: var(--color-danger-soft);
        border: 1px solid var(--color-danger-border);
        border-radius: var(--radius-md);
        color: var(--color-danger);
        font-size: var(--text-sm);
      }
      .loading-state {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: var(--space-4);
        padding: 40px var(--space-5);
        color: var(--color-gray-500);
      }
      .spinner {
        width: 28px;
        height: 28px;
        border: 3px solid var(--color-gray-200);
        border-top-color: var(--color-primary);
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
      }
      .stat-row {
        display: flex;
        gap: var(--space-4);
      }
      .stat {
        flex: 1;
        padding: var(--space-4);
        background: var(--color-gray-50);
        border-radius: var(--radius-md);
        display: flex;
        flex-direction: column;
        gap: 4px;
      }
      .stat__label {
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .stat__value {
        font-family: var(--font-mono);
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        color: var(--color-gray-900);
      }
      .block {
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
      }
      .block__label {
        margin: 0;
        font-size: var(--text-2xs);
        font-weight: var(--weight-bold);
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: var(--color-gray-500);
      }
      .block__content {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        line-height: var(--leading-normal);
      }
      .warning {
        padding: var(--space-4) var(--space-5);
        background: var(--color-warning-soft);
        border: 1px solid var(--color-warning-border);
        border-radius: var(--radius-md);
        color: var(--color-warning);
        font-size: var(--text-sm);
      }
      .params {
        display: grid;
        grid-template-columns: max-content 1fr;
        gap: 4px 12px;
        margin: 0;
        padding: var(--space-3);
        background: var(--color-gray-50);
        border-radius: var(--radius-sm);
        font-size: var(--text-sm);
      }
      .params__row {
        display: contents;
      }
      .params dt {
        color: var(--color-gray-500);
      }
      .params dd {
        margin: 0;
      }
      .params code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-700);
        word-break: break-all;
      }
      .id-list {
        list-style: none;
        margin: 0;
        padding: 0;
        display: flex;
        flex-direction: column;
        gap: 2px;
      }
      .id-list li code {
        font-family: var(--font-mono);
        font-size: var(--text-xs);
        color: var(--color-gray-600);
        background: var(--color-gray-100);
        padding: 2px 8px;
        border-radius: var(--radius-xs);
        display: inline-block;
      }
      .id-list .more {
        font-size: var(--text-xs);
        color: var(--color-gray-500);
        font-style: italic;
        padding: 2px 4px;
      }
      .empty {
        margin: 0;
        padding: var(--space-5);
        text-align: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        padding: 0 var(--space-6);
        border: 1px solid transparent;
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: var(--weight-semibold);
        cursor: pointer;
        transition: all 150ms var(--easing-standard);
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover {
        background: var(--color-gray-50);
      }
      @media (max-width: 600px) {
        .modal-overlay {
          padding: 0;
          align-items: flex-end;
        }
        .modal {
          width: 100%;
          max-height: 92dvh;
          border-radius: var(--radius-xl) var(--radius-xl) 0 0;
        }
        .modal__footer .btn {
          flex: 1;
        }
      }
    `,
  ],
})
export class DryRunPreviewModalComponent {
  readonly loading = input<boolean>(false);
  readonly result = input<DryRunResult | null>(null);
  readonly errorMessage = input<string | null>(null);

  readonly close = output<void>();
  readonly run = output<void>();

  protected hasParams(): boolean {
    const r = this.result();
    return !!r && Object.keys(r.actionParams).length > 0;
  }

  protected params(): readonly { key: string; value: string }[] {
    const r = this.result();
    if (!r) return [];
    return Object.entries(r.actionParams).map(([key, value]) => ({
      key,
      value: typeof value === 'string' ? value : JSON.stringify(value),
    }));
  }

  protected onClose(): void {
    this.close.emit();
  }

  protected onRun(): void {
    this.run.emit();
  }
}
