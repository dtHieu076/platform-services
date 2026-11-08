import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { DIALOG_DATA, DialogRef } from '@angular/cdk/dialog';

export interface ConfirmDialogData {
  title?: string;
  message?: string;
  confirmLabel?: string;
  cancelLabel?: string;
  danger?: boolean;
}

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="confirm-dialog">
      <h2 class="confirm-dialog__title">
        {{ data.title || ('common.confirmDialog.defaultTitle' | translate) }}
      </h2>
      <p class="confirm-dialog__message">
        {{ data.message || ('common.confirmDialog.defaultMessage' | translate) }}
      </p>
      <div class="confirm-dialog__actions">
        <button type="button" class="btn btn--secondary" (click)="onCancel()">
          {{ data.cancelLabel || ('common.actions.cancel' | translate) }}
        </button>
        <button
          type="button"
          class="btn"
          [class.btn--danger]="data.danger"
          [class.btn--primary]="!data.danger"
          (click)="onConfirm()">
          {{ data.confirmLabel || ('common.actions.confirm' | translate) }}
        </button>
      </div>
    </div>
  `,
  styles: [
    `
      :host {
        --ink: #15243b;
        --ink-strong: #14284b;
        --ink-dark: #1b355d;
        --muted: #637083;
        --line: #dce2e9;
        --surface: #ffffff;
        --surface-soft: #f8fafc;
        --danger: #b91c1c;
        --font-sans: 'Be Vietnam Pro', sans-serif;
        --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      }
      *,
      *::before,
      *::after {
        box-sizing: border-box;
      }

      .confirm-dialog {
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 16px;
        padding: 28px;
        max-width: 480px;
        min-width: 320px;
        box-shadow: 0 24px 60px rgba(21, 36, 59, 0.15);
        font-family: var(--font-sans);
        color: var(--ink);
        font-size: 13px;
      }

      .confirm-dialog__title {
        margin: 0 0 12px;
        font-family: var(--font-display);
        font-size: 22px;
        font-weight: 500;
        line-height: 1.3;
        color: var(--ink);
      }

      .confirm-dialog__message {
        margin: 0 0 24px;
        font-size: 13px;
        line-height: 1.7;
        color: var(--muted);
      }

      .confirm-dialog__actions {
        display: flex;
        justify-content: flex-end;
        gap: 8px;
      }

      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 40px;
        padding: 0 20px;
        border: 1px solid transparent;
        border-radius: 7px;
        font: inherit;
        font-size: 12px;
        font-weight: 500;
        cursor: pointer;
        transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
      }
      .btn:focus-visible {
        outline: 2px solid #b6430e;
        outline-offset: 3px;
      }

      .btn--primary {
        background: var(--ink-strong);
        color: #fff;
      }
      .btn--primary:hover {
        background: var(--ink-dark);
      }

      .btn--secondary {
        background: var(--surface);
        color: var(--ink);
        border-color: var(--line);
      }
      .btn--secondary:hover {
        background: var(--surface-soft);
        border-color: #a8b4c4;
      }

      .btn--danger {
        background: var(--danger);
        color: #fff;
      }
      .btn--danger:hover {
        background: #991b1b;
      }
    `,
  ],
})
export class ConfirmDialogComponent {
  readonly data = inject<ConfirmDialogData>(DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(DialogRef<boolean>);
  onConfirm(): void {
    this.dialogRef.close(true);
  }
  onCancel(): void {
    this.dialogRef.close(false);
  }
}
