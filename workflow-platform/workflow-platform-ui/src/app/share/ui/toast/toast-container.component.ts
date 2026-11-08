import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ToastService } from './toast.service';

@Component({
  selector: 'app-toast-container',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="toast-stack">
      @for (t of toast.toasts(); track t.id) {
        <div class="toast toast--{{ t.type }}" (click)="toast.dismiss(t.id)" role="status">
          <span class="toast__dot" aria-hidden="true"></span>
          <span class="toast__message">{{ t.message }}</span>
          <button
            class="toast__close"
            type="button"
            aria-label="Close"
            (click)="toast.dismiss(t.id); $event.stopPropagation()">
            ×
          </button>
        </div>
      }
    </div>
  `,
  styles: [
    `
      :host {
        --ink: #15243b;
        --muted: #637083;
        --line: #dce2e9;
        --surface: #ffffff;
        --success: #047857;
        --danger: #b91c1c;
        --warning: #92400e;
        --info: #14284b;
        --font-sans: 'Be Vietnam Pro', sans-serif;
      }

      .toast-stack {
        position: fixed;
        top: 16px;
        right: 16px;
        z-index: 9999;
        display: flex;
        flex-direction: column;
        gap: 8px;
        max-width: 400px;
        font-family: var(--font-sans);
      }

      .toast {
        display: flex;
        align-items: center;
        gap: 10px;
        padding: 12px 14px;
        background: var(--surface);
        border: 1px solid var(--line);
        border-radius: 7px;
        box-shadow: 0 12px 32px rgba(21, 36, 59, 0.08);
        color: var(--ink);
        font-size: 13px;
        line-height: 1.6;
        cursor: pointer;
        animation: toast-in 200ms cubic-bezier(0.16, 1, 0.3, 1);
      }

      .toast__dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: currentColor;
        flex-shrink: 0;
      }

      .toast__message {
        flex: 1;
        min-width: 0;
      }

      .toast__close {
        border: 0;
        background: transparent;
        color: var(--muted);
        font-size: 18px;
        line-height: 1;
        padding: 2px 4px;
        cursor: pointer;
        border-radius: 4px;
        transition: background 120ms;
      }
      .toast__close:hover {
        background: #f3f5f8;
        color: var(--ink);
      }

      /* Variant: chỉ đổi màu dot + chữ, không tô nền */
      .toast--success {
        color: var(--success);
      }
      .toast--error {
        color: var(--danger);
      }
      .toast--warning {
        color: var(--warning);
      }
      .toast--info {
        color: var(--info);
      }

      .toast--success .toast__message,
      .toast--error .toast__message,
      .toast--warning .toast__message,
      .toast--info .toast__message {
        color: var(--ink);
      }

      @keyframes toast-in {
        from {
          transform: translateX(20px);
          opacity: 0;
        }
        to {
          transform: translateX(0);
          opacity: 1;
        }
      }
    `,
  ],
})
export class ToastContainerComponent {
  protected readonly toast = inject(ToastService);
}
