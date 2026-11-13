import { ChangeDetectionStrategy, Component, HostListener, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { A11yModule } from '@angular/cdk/a11y';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-performance-help-modal',
  standalone: true,
  imports: [RouterLink, TranslatePipe, A11yModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (open()) {
      <div class="overlay" (click)="onBackdropClick()" cdkTrapFocus [cdkTrapFocusAutoCapture]="true">
        <div
          class="modal"
          role="dialog"
          aria-modal="true"
          aria-labelledby="perf-help-title"
          (click)="$event.stopPropagation()">
          <header class="modal__head">
            <h2 id="perf-help-title" class="modal__title">
              {{ 'selfhealing.performance.onboarding.title' | translate }}
            </h2>
            <button type="button" class="modal__close" (click)="onClose()" aria-label="Đóng">×</button>
          </header>

          <div class="modal__body">
            <p class="intro">{{ 'selfhealing.performance.onboarding.body' | translate }}</p>

            <ul class="bullet-list">
              <li>{{ 'selfhealing.performance.onboarding.bullet1' | translate }}</li>
              <li>{{ 'selfhealing.performance.onboarding.bullet2' | translate }}</li>
              <li>{{ 'selfhealing.performance.onboarding.bullet3' | translate }}</li>
            </ul>

            <div class="note">
              <strong>{{ 'selfhealing.performance.onboarding.noteTitle' | translate }}</strong>
              <p>{{ 'selfhealing.performance.onboarding.noteBody' | translate }}</p>
              <a routerLink="/selfhealing" class="note__link" (click)="onClose()">
                {{ 'selfhealing.performance.onboarding.noteLink' | translate }}
              </a>
            </div>
          </div>

          <footer class="modal__footer">
            <button type="button" class="btn btn--primary" (click)="onClose()">
              {{ 'selfhealing.performance.onboarding.dismiss' | translate }}
            </button>
          </footer>
        </div>
      </div>
    }
  `,
  styles: [
    `
      .overlay {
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
        width: min(100%, 640px);
        max-height: calc(100dvh - 40px);
        display: flex;
        flex-direction: column;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: var(--radius-xl);
        box-shadow: var(--shadow-modal);
        overflow: hidden;
      }
      .modal__head {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: var(--space-5);
        padding: var(--space-7) var(--space-8);
        border-bottom: 1px solid var(--line-soft);
      }
      .modal__title {
        margin: 0;
        font-family: var(--font-display);
        font-size: var(--text-xl);
        font-weight: 500;
        color: var(--ink);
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
        color: var(--muted);
        font-size: 22px;
        line-height: 1;
        cursor: pointer;
      }
      .modal__close:hover {
        background: var(--surface-hover);
        color: var(--ink);
      }
      .modal__body {
        padding: var(--space-7) var(--space-8);
        overflow-y: auto;
        display: flex;
        flex-direction: column;
        gap: var(--space-5);
        flex: 1 1 auto;
        min-height: 0;
      }
      .intro {
        margin: 0;
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--ink);
      }
      .bullet-list {
        margin: 0;
        padding-left: var(--space-6);
        display: flex;
        flex-direction: column;
        gap: var(--space-2);
        font-size: var(--text-base);
        line-height: var(--leading-relaxed);
        color: var(--ink);
      }
      .note {
        padding: var(--space-5);
        background: #fffbeb;
        border: 1px solid #fde68a;
        border-left: 3px solid var(--warning);
        border-radius: var(--radius-md);
      }
      .note strong {
        display: block;
        margin-bottom: var(--space-2);
        color: var(--warning);
        font-size: var(--text-sm);
      }
      .note p {
        margin: 0 0 var(--space-3);
        font-size: var(--text-sm);
        line-height: var(--leading-relaxed);
        color: var(--ink);
      }
      .note__link {
        color: var(--accent-ink);
        font-size: var(--text-sm);
        font-weight: 500;
        text-decoration: none;
      }
      .note__link:hover {
        text-decoration: underline;
        text-underline-offset: 4px;
      }
      .modal__footer {
        display: flex;
        justify-content: flex-end;
        gap: var(--space-3);
        padding: var(--space-5) var(--space-8);
        border-top: 1px solid var(--line-soft);
      }
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 40px;
        padding: 0 var(--space-6);
        border-radius: var(--radius-md);
        font: inherit;
        font-size: var(--text-base);
        font-weight: 500;
        cursor: pointer;
      }
      .btn--primary {
        background: var(--ink-strong);
        color: #fff;
        border: 0;
      }
      .btn--primary:hover {
        background: var(--ink-dark);
      }
      @media (max-width: 600px) {
        .overlay {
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
export class PerformanceHelpModalComponent {
  readonly open = input.required<boolean>();
  readonly close = output<void>();

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    if (this.open()) this.close.emit();
  }

  protected onClose(): void {
    this.close.emit();
  }

  protected onBackdropClick(): void {
    this.close.emit();
  }
}
