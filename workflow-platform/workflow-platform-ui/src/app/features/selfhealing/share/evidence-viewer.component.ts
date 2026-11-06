import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

interface RenderedSegment {
  readonly id: number;
  readonly text: string;
  readonly redacted: boolean;
}

@Component({
  selector: 'app-evidence-viewer',
  standalone: true,
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (open()) {
      <div class="modal-overlay" (click)="onClose()">
        <div class="modal" (click)="$event.stopPropagation()">
          <header class="modal__header">
            <div>
              <h2 class="modal__title">{{ title() }}</h2>
              @if (sourceRef(); as ref) {
                <p class="modal__subtitle">
                  <code>{{ ref }}</code>
                </p>
              }
            </div>
            <button type="button" class="modal__close" (click)="onClose()" aria-label="Đóng">×</button>
          </header>

          <div class="modal__body">
            @if (loading()) {
              <div class="loading">
                <div class="spinner"></div>
                <span>{{ 'common.status.loading' | translate }}</span>
              </div>
            } @else if (!prettyContent()) {
              <p class="empty">{{ 'common.status.noData' | translate }}</p>
            } @else {
              <div class="code-block">
                @for (seg of segments(); track seg.id) {
                  @if (seg.redacted) {
                    <span class="redacted">{{ seg.text }}</span>
                  } @else {
                    <span>{{ seg.text }}</span>
                  }
                }
              </div>
            }
          </div>

          <footer class="modal__footer">
            <button type="button" class="btn btn--secondary" (click)="onClose()">
              {{ 'common.actions.close' | translate }}
            </button>
            <button type="button" class="btn btn--primary" [disabled]="!prettyContent()" (click)="onCopy()">
              {{ (copied() ? 'selfhealing.evidence.copied' : 'selfhealing.evidence.copy') | translate }}
            </button>
          </footer>
        </div>
      </div>
    }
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
        animation: fade-in 150ms ease-out;
      }
      @keyframes fade-in {
        from {
          opacity: 0;
        }
        to {
          opacity: 1;
        }
      }

      .modal {
        width: min(100%, 860px);
        max-height: calc(100dvh - 40px);
        overflow: hidden;
        display: flex;
        flex-direction: column;
        background: var(--bg-surface);
        border: 1px solid var(--border-color);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-modal);
        animation: modal-in 200ms var(--easing-standard);
      }
      @keyframes modal-in {
        from {
          opacity: 0;
          transform: translateY(12px) scale(0.98);
        }
        to {
          opacity: 1;
          transform: translateY(0) scale(1);
        }
      }

      .modal__header {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-6);
        padding: var(--space-7) var(--space-8);
        border-bottom: 1px solid var(--color-gray-100);
        flex-shrink: 0;
      }
      .modal__title {
        margin: 0 0 4px;
        font-size: var(--text-xl);
        font-weight: var(--weight-bold);
        letter-spacing: -0.01em;
        color: var(--color-gray-900);
      }
      .modal__subtitle {
        margin: 0;
        font-size: var(--text-sm);
        color: var(--color-gray-500);
      }
      .modal__subtitle code {
        font-family: var(--font-mono);
        background: var(--color-gray-100);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
      }
      .modal__close {
        display: grid;
        place-items: center;
        width: 30px;
        height: 30px;
        flex-shrink: 0;
        padding: 0;
        border: 0;
        border-radius: var(--radius-sm);
        background: transparent;
        color: var(--color-gray-500);
        font-size: 22px;
        line-height: 1;
        cursor: pointer;
      }
      .modal__close:hover {
        background: var(--color-gray-100);
        color: var(--color-gray-800);
      }

      .modal__body {
        flex: 1 1 auto;
        overflow-y: auto;
        padding: var(--space-8);
        min-height: 0;
      }
      .modal__footer {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-4);
        padding: var(--space-6) var(--space-8);
        border-top: 1px solid var(--color-gray-100);
        flex-shrink: 0;
      }

      .loading {
        display: flex;
        align-items: center;
        gap: 10px;
        padding: 40px;
        justify-content: center;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }
      .spinner {
        width: 20px;
        height: 20px;
        border: 2px solid var(--color-gray-200);
        border-top-color: var(--color-primary);
        border-radius: 50%;
        animation: spin 0.7s linear infinite;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
      }
      .empty {
        text-align: center;
        padding: 40px 20px;
        color: var(--color-gray-500);
        font-size: var(--text-sm);
      }

      .code-block {
        margin: 0;
        padding: var(--space-5);
        background: var(--color-gray-50);
        border: 1px solid var(--color-gray-200);
        border-radius: var(--radius-md);
        font-family: var(--font-mono);
        font-size: var(--text-sm);
        color: var(--color-gray-700);
        white-space: pre-wrap;
        word-break: break-word;
        line-height: 1.55;
        overflow-x: auto;
      }
      .redacted {
        background: var(--color-danger-soft);
        color: var(--color-danger);
        padding: 1px 6px;
        border-radius: var(--radius-xs);
        font-weight: var(--weight-bold);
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
        white-space: nowrap;
        cursor: pointer;
        transition: all 150ms var(--easing-standard);
      }
      .btn:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
      .btn--primary {
        background: var(--color-primary);
        color: #fff;
      }
      .btn--primary:hover:not(:disabled) {
        background: var(--color-primary-dark);
      }
      .btn--secondary {
        background: #fff;
        color: var(--color-gray-700);
        border-color: var(--color-gray-300);
      }
      .btn--secondary:hover:not(:disabled) {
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
export class EvidenceViewerComponent {
  readonly open = input<boolean>(false);
  readonly title = input<string>('');
  readonly sourceRef = input<string | null>(null);
  readonly content = input<unknown>(null);
  readonly loading = input<boolean>(false);

  readonly close = output<void>();

  protected readonly copied = signal(false);

  protected readonly prettyContent = computed(() => {
    const c = this.content();
    if (c == null) return '';
    if (typeof c === 'string') return c;
    try {
      return JSON.stringify(c, null, 2);
    } catch {
      return String(c);
    }
  });

  protected readonly segments = computed<RenderedSegment[]>(() => {
    const text = this.prettyContent();
    if (!text) return [];
    const parts = text.split(/(\[REDACTED\])/g);
    return parts.map((part, idx) => ({
      id: idx,
      text: part,
      redacted: part === '[REDACTED]',
    }));
  });

  protected onClose(): void {
    this.close.emit();
  }

  protected async onCopy(): Promise<void> {
    const text = this.prettyContent();
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 1500);
    } catch {
      // noop — clipboard có thể bị chặn trên một số browser
    }
  }
}
