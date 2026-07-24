import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ToastService } from './toast.service';

@Component({
    selector: 'app-toast-container',
    standalone: true,
    imports: [CommonModule],
    template: `
    <div class="toast-container">
      @for (t of toast.toasts(); track t.id) {
        <div class="toast toast-{{ t.type }}" (click)="toast.dismiss(t.id)">
          <span>{{ t.message }}</span>
          <button class="toast-close" (click)="toast.dismiss(t.id); $event.stopPropagation()">×</button>
        </div>
      }
    </div>
  `,
    styles: [`
    .toast-container {
      position: fixed; top: 16px; right: 16px; z-index: 9999;
      display: flex; flex-direction: column; gap: 8px; max-width: 400px;
    }
    .toast {
      display: flex; justify-content: space-between; align-items: center;
      gap: 12px; padding: 12px 16px; border-radius: 8px;
      color: white; font-size: 13px; font-weight: 500;
      box-shadow: 0 4px 12px rgba(0,0,0,0.15); cursor: pointer;
      animation: slideIn 0.25s ease-out;
    }
    .toast-success { background: var(--color-success); }
    .toast-error { background: var(--color-error); }
    .toast-info { background: var(--color-primary); }
    .toast-warning { background: var(--color-warning); }
    .toast-close {
      background: transparent; border: none; color: white;
      font-size: 18px; cursor: pointer; padding: 0 4px;
    }
    @keyframes slideIn {
      from { transform: translateX(100%); opacity: 0; }
      to { transform: translateX(0); opacity: 1; }
    }
  `]
})
export class ToastContainerComponent {
    protected readonly toast = inject(ToastService);
}