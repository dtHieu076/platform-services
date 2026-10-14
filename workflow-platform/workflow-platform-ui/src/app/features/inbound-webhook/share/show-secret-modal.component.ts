import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-show-secret-modal',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="modal-overlay">
      <div class="modal" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <h2>{{ title() }}</h2>
        </header>

        <div class="modal__body">
          <div class="warning-box">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path
                d="M12 9v2m0 4h.01M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z" />
            </svg>
            <p>{{ warning() }}</p>
          </div>

          <div class="field">
            <label>Webhook URL</label>
            <div class="input-with-copy">
              <code class="mono">{{ publicUrl() }}</code>
              <button type="button" class="btn btn--copy" [class.btn--copy-success]="urlCopied()" (click)="copyUrl()">
                {{ urlCopied() ? '✓ Copied' : 'Copy' }}
              </button>
            </div>
          </div>

          <div class="field">
            <label>Checksum Key</label>
            <div class="input-with-copy">
              <code class="mono">{{ checksumKey() }}</code>
              <button type="button" class="btn btn--copy" [class.btn--copy-success]="keyCopied()" (click)="copyKey()">
                {{ keyCopied() ? '✓ Copied' : 'Copy' }}
              </button>
            </div>
          </div>

          <label class="checkbox-label">
            <input type="checkbox" [checked]="acknowledged()" (change)="toggleAck()" />
            <span>Tôi đã sao chép và lưu trữ cả URL và Checksum Key an toàn.</span>
          </label>
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--primary" [disabled]="!acknowledged()" (click)="onClose()">Đóng</button>
        </footer>
      </div>
    </div>
  `,
  styles: [
    `
      .modal-overlay {
        position: fixed;
        inset: 0;
        background: rgba(15, 23, 42, 0.55);
        display: flex;
        align-items: center;
        justify-content: center;
        z-index: 1000;
        padding: 16px;
      }

      .modal {
        background: #fff;
        border-radius: 12px;
        max-width: 560px;
        width: 100%;
        max-height: 90vh;
        display: flex;
        flex-direction: column;
        overflow: hidden;
        box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
      }

      .modal__header {
        padding: 18px 22px;
        border-bottom: 1px solid #e5e7eb;
      }

      .modal__header h2 {
        margin: 0;
        font-size: 17px;
        font-weight: 700;
        color: #111827;
      }

      .modal__body {
        padding: 20px 22px;
        display: flex;
        flex-direction: column;
        gap: 16px;
        overflow-y: auto;
      }

      .modal__footer {
        padding: 14px 22px;
        border-top: 1px solid #e5e7eb;
        display: flex;
        justify-content: flex-end;
        background: #f9fafb;
      }

      .warning-box {
        display: flex;
        align-items: flex-start;
        gap: 10px;
        padding: 12px 14px;
        background: #fef2f2;
        border: 1px solid #fecaca;
        border-radius: 8px;
        color: #b91c1c;
      }

      .warning-box svg {
        width: 20px;
        height: 20px;
        flex-shrink: 0;
        margin-top: 1px;
      }

      .warning-box p {
        margin: 0;
        font-size: 12px;
        line-height: 1.5;
      }

      .field {
        display: flex;
        flex-direction: column;
        gap: 6px;
      }

      .field label {
        font-size: 12px;
        font-weight: 600;
        color: #4b5563;
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }

      .input-with-copy {
        display: flex;
        align-items: stretch;
        gap: 8px;
        background: #f9fafb;
        border: 1px solid #d1d5db;
        border-radius: 8px;
        padding: 6px 6px 6px 12px;
      }

      .mono {
        flex: 1;
        font-family: 'SF Mono', 'Monaco', monospace;
        font-size: 12px;
        color: #111827;
        word-break: break-all;
        align-self: center;
        padding: 4px 0;
      }

      .btn--copy {
        padding: 6px 12px;
        border-radius: 6px;
        border: 1px solid #d1d5db;
        background: #fff;
        font-size: 12px;
        font-weight: 600;
        cursor: pointer;
        white-space: nowrap;
      }

      .btn--copy:hover {
        background: #f3f4f6;
      }

      .btn--copy-success {
        background: #d1fae5;
        color: #065f46;
        border-color: #a7f3d0;
      }

      .checkbox-label {
        display: flex;
        align-items: flex-start;
        gap: 8px;
        padding-top: 4px;
        font-size: 13px;
        color: #374151;
        cursor: pointer;
      }

      .checkbox-label input {
        margin-top: 3px;
      }

      /* ============================================================
         Base .btn
         ============================================================ */
      .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        min-height: 36px;
        padding: 0 16px;
        border-radius: 8px;
        font-size: 13px;
        font-weight: 600;
        cursor: pointer;
        border: 1px solid transparent;
      }

      /* ✅ Fix: tách .btn--primary ra selector riêng thay vì &--primary */
      .btn--primary {
        background: #2563eb;
        color: #fff;
      }

      .btn--primary:hover:not(:disabled) {
        background: #1d4ed8;
      }

      .btn--primary:disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ShowSecretModalComponent {
  readonly title = input<string>('Checksum Key (chỉ hiển thị một lần)');
  readonly publicUrl = input.required<string>();
  readonly checksumKey = input.required<string>();
  readonly warning = input<string>('Checksum Key chỉ hiển thị DUY NHẤT 01 LẦN. Vui lòng sao chép và lưu trữ ngay.');

  readonly close = output<void>();

  protected readonly urlCopied = signal(false);
  protected readonly keyCopied = signal(false);
  protected readonly acknowledged = signal(false);

  protected async copyUrl(): Promise<void> {
    await this.copyToClipboard(this.publicUrl());
    this.urlCopied.set(true);
    setTimeout(() => this.urlCopied.set(false), 2500);
  }

  protected async copyKey(): Promise<void> {
    await this.copyToClipboard(this.checksumKey());
    this.keyCopied.set(true);
    setTimeout(() => this.keyCopied.set(false), 2500);
  }

  protected toggleAck(): void {
    this.acknowledged.update((v) => !v);
  }

  protected onClose(): void {
    if (!this.acknowledged()) return;
    this.close.emit();
  }

  private async copyToClipboard(value: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(value);
    } catch {
      // Fallback: tạo textarea tạm
      const el = document.createElement('textarea');
      el.value = value;
      document.body.appendChild(el);
      el.select();
      document.execCommand('copy');
      document.body.removeChild(el);
    }
  }
}
