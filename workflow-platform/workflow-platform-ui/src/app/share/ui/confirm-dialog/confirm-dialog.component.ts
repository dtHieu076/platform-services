import { Component, ChangeDetectionStrategy, inject } from "@angular/core";
import { CommonModule } from "@angular/common";
import { TranslatePipe } from "@ngx-translate/core";
import { DIALOG_DATA, DialogRef } from "@angular/cdk/dialog";

export interface ConfirmDialogData {
  title?: string;
  message?: string;
  confirmLabel?: string;
  cancelLabel?: string;
  danger?: boolean;
}

@Component({
  selector: "app-confirm-dialog",
  standalone: true,
  imports: [CommonModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="confirm-dialog">
      <h2 class="title">
        {{ data.title || ("common.confirmDialog.defaultTitle" | translate) }}
      </h2>
      <p class="message">
        {{ data.message || ("common.confirmDialog.defaultMessage" | translate) }}
      </p>
      <div class="actions">
        <button type="button" class="btn btn-secondary" (click)="onCancel()">
          {{ data.cancelLabel || ("common.actions.cancel" | translate) }}
        </button>
        <button
          type="button"
          class="btn"
          [class.btn-danger]="data.danger"
          [class.btn-primary]="!data.danger"
          (click)="onConfirm()"
        >
          {{ data.confirmLabel || ("common.actions.confirm" | translate) }}
        </button>
      </div>
    </div>
  `,
  styles: [`
    .confirm-dialog {
      background: white; padding: 24px; border-radius: 12px;
      max-width: 480px; min-width: 320px;
      box-shadow: 0 25px 50px -12px rgba(0,0,0,0.25);
    }
    .title { margin: 0 0 12px; font-size: 18px; font-weight: 700; color: #111827; }
    .message { margin: 0 0 24px; color: #4b5563; line-height: 1.5; }
    .actions { display: flex; justify-content: flex-end; gap: 12px; }
    .btn {
      padding: 8px 20px; border-radius: 8px; font-weight: 600; font-size: 14px;
      cursor: pointer; border: none; transition: all 0.2s;
    }
    .btn-primary { background: #4f46e5; color: white; }
    .btn-primary:hover { background: #4338ca; }
    .btn-secondary { background: #f3f4f6; color: #374151; }
    .btn-secondary:hover { background: #e5e7eb; }
    .btn-danger { background: #dc2626; color: white; }
    .btn-danger:hover { background: #b91c1c; }
  `]
})
export class ConfirmDialogComponent {
  readonly data = inject<ConfirmDialogData>(DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(DialogRef<boolean>);
  onConfirm(): void { this.dialogRef.close(true); }
  onCancel(): void { this.dialogRef.close(false); }
}