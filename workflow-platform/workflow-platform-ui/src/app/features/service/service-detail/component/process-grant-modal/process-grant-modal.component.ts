import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TypedHttpClient } from '../../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../../core/context/env-context.service';
import { PageResponse } from '../../../../../share/contracts/http';

interface ProcessOption {
  readonly id: string;
  readonly name: string;
  readonly bpmnProcessId: string;
  readonly latestVersion: number;
  readonly status: string;
}

interface SubmitPayload {
  readonly processDefinitionIds: string[];
  readonly reason: string;
}

@Component({
  selector: 'app-process-grant-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="modal-overlay" (click)="onOverlayClick($event)">
      <section class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <header class="modal__header">
          <div>
            <h2 class="modal__title">Cấp quyền Process</h2>
            <p class="modal__subtitle">Chọn các process mà service được phép khởi tạo.</p>
          </div>
          <button
            type="button"
            class="modal__close"
            [disabled]="submitting()"
            (click)="onCancel()"
            aria-label="Đóng">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                 stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </header>

        <div class="modal__form">
          @if (loading()) {
            <div class="state-card state-card--loading">
              <div class="spinner"></div>
              <p>Đang tải danh sách process...</p>
            </div>
          } @else if (loadError(); as err) {
            <div class="alert alert--error" role="alert">
              <svg class="alert__icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                   stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <circle cx="12" cy="12" r="9" />
                <path d="M12 8v5M12 16.5h.01" />
              </svg>
              <div class="alert__body">
                <p class="alert__message">{{ err }}</p>
              </div>
            </div>
          } @else if (options().length === 0) {
            <div class="state-card state-card--empty">
              <p>Chưa có process nào trong environment này.</p>
            </div>
          } @else {
            <p class="modal__hint">
              Có <strong>{{ options().length }}</strong> process trong environment.
              Chọn những process mà service được phép khởi tạo.
            </p>

            <div class="process-list">
              @for (opt of options(); track opt.id) {
                <label
                  class="process-item"
                  [class.process-item--selected]="isSelected(opt.id)"
                  [class.process-item--disabled]="submitting()">
                  <input
                    type="checkbox"
                    class="process-item__input"
                    [checked]="isSelected(opt.id)"
                    [disabled]="submitting()"
                    (change)="onToggle(opt.id)" />
                  <span class="process-item__check" aria-hidden="true">
                    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"
                         stroke-linecap="round" stroke-linejoin="round">
                      <path d="M5 13l4 4L19 7" />
                    </svg>
                  </span>

                  <div class="process-item__body">
                    <div class="process-item__name">
                      {{ opt.name || opt.bpmnProcessId }}
                    </div>
                    <div class="process-item__meta">
                      <span class="code-inline">{{ opt.bpmnProcessId }}</span>
                      <span class="version-chip">v{{ opt.latestVersion }}</span>
                      @if (opt.status && opt.status !== 'active') {
                        <span class="status-pill status-pill--warning">
                          <span class="status-pill__dot" aria-hidden="true"></span>
                          {{ opt.status }}
                        </span>
                      }
                    </div>
                  </div>
                </label>
              }
            </div>

            <div class="form-field">
              <label class="form-field__label" for="grant-reason">
                Lý do thay đổi <span class="form-field__required">*</span>
              </label>
              <textarea
                id="grant-reason"
                class="form-field__textarea"
                rows="3"
                [value]="reason()"
                [disabled]="submitting()"
                (input)="onReasonChange($any($event.target).value)"
                placeholder="Tối thiểu 10 ký tự..."></textarea>
              @if (reasonError(); as err) {
                <p class="form-field__error">{{ err }}</p>
              }
            </div>
          }
        </div>

        <footer class="modal__footer">
          <button type="button" class="btn btn--secondary" [disabled]="submitting()" (click)="onCancel()">
            Hủy
          </button>
          <button type="button" class="btn btn--primary" [disabled]="!canSubmit()" (click)="onSubmit()">
            @if (submitting()) {
              <span class="btn__spinner" aria-hidden="true"></span>
              <span>Đang lưu...</span>
            } @else {
              <span>Lưu thay đổi ({{ selectedCount() }})</span>
            }
          </button>
        </footer>
      </section>
    </div>
  `,
  styles: [`
    :host {
      --ink:           #15243b;
      --ink-strong:    #14284b;
      --ink-dark:      #1b355d;
      --muted:         #637083;
      --accent-ink:    #b6430e;
      --line:          #dce2e9;
      --line-soft:     #e9edf2;
      --surface:       #ffffff;
      --surface-soft:  #f8fafc;
      --surface-hover: #f3f5f8;
      --danger:        #b91c1c;
      --danger-soft:   #fee2e2;
      --danger-border: #f0caca;
      --warning:       #92400e;
      --warning-soft:  #fef3c7;
      --warning-border:#fde68a;
      --font-sans:    'Be Vietnam Pro', sans-serif;
      --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      --easing:       cubic-bezier(0.16, 1, 0.3, 1);
      display: block;
    }

    *, *::before, *::after { box-sizing: border-box; }

    .modal-overlay {
      position: fixed;
      inset: 0;
      z-index: 1000;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 20px;
      background: rgba(21, 36, 59, 0.4);
      backdrop-filter: blur(2px);
    }

    .modal {
      width: min(100%, 640px);
      max-height: calc(100dvh - 40px);
      display: flex;
      flex-direction: column;
      overflow: hidden;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 16px;
      box-shadow: 0 24px 60px rgba(21, 36, 59, 0.15);
      font-family: var(--font-sans);
      font-size: 13px;
      color: var(--ink);
    }

    .modal__header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 16px;
      padding: 24px 28px;
      border-bottom: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    .modal__title {
      margin: 0;
      font-family: var(--font-display);
      font-size: 22px;
      font-weight: 500;
      line-height: 1.3;
      letter-spacing: 0;
      color: var(--ink);
    }

    .modal__subtitle {
      margin: 6px 0 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
    }

    .modal__close {
      display: grid;
      place-items: center;
      width: 30px;
      height: 30px;
      padding: 0;
      flex-shrink: 0;
      border: 0;
      border-radius: 7px;
      background: transparent;
      color: var(--muted);
      cursor: pointer;
      transition: background 150ms var(--easing), color 150ms var(--easing);
    }
    .modal__close svg { width: 16px; height: 16px; }
    .modal__close:hover:not(:disabled) { background: var(--surface-soft); color: var(--ink); }
    .modal__close:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .modal__close:disabled { opacity: 0.5; cursor: not-allowed; }

    .modal__form {
      display: flex;
      flex-direction: column;
      gap: 18px;
      padding: 24px 28px;
      overflow-y: auto;
      flex: 1 1 auto;
      min-height: 0;
    }

    .modal__hint {
      margin: 0;
      font-size: 12px;
      line-height: 1.7;
      color: var(--muted);
    }
    .modal__hint strong { color: var(--ink); font-weight: 500; }

    .modal__footer {
      display: flex;
      justify-content: flex-end;
      gap: 10px;
      padding: 20px 28px 24px;
      border-top: 1px solid var(--line-soft);
      flex-shrink: 0;
    }

    /* ============================================================
       States
       ============================================================ */
    .state-card {
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 12px;
    }
    .state-card--loading {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 14px;
      padding: 48px 24px;
      text-align: center;
    }
    .state-card--loading p { margin: 0; font-size: 12px; color: var(--muted); }
    .state-card--empty {
      padding: 40px 24px;
      text-align: center;
      color: var(--muted);
      font-size: 13px;
      line-height: 1.7;
    }

    .spinner {
      width: 24px;
      height: 24px;
      border: 2px solid var(--line-soft);
      border-top-color: var(--ink-strong);
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }

    .alert {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 12px 14px;
      border-radius: 7px;
      font-size: 12px;
      line-height: 1.7;
    }
    .alert__icon { width: 18px; height: 18px; flex-shrink: 0; margin-top: 1px; }
    .alert__body { flex: 1; min-width: 0; }
    .alert__message { margin: 0; font-size: 12px; }
    .alert--error {
      background: var(--danger-soft);
      border: 1px solid var(--danger-border);
      color: var(--danger);
    }
    .alert--error .alert__message { color: #862222; }

    /* ============================================================
       Process list
       ============================================================ */
    .process-list {
      display: flex;
      flex-direction: column;
      gap: 6px;
      max-height: 320px;
      overflow-y: auto;
      padding: 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line);
      border-radius: 12px;
    }

    .process-item {
      display: flex;
      align-items: flex-start;
      gap: 12px;
      padding: 10px 12px;
      background: var(--surface);
      border: 1px solid var(--line-soft);
      border-radius: 7px;
      cursor: pointer;
      transition: background 150ms var(--easing), border-color 150ms var(--easing);
    }
    .process-item:hover {
      background: var(--surface-soft);
      border-color: var(--line);
    }
    .process-item--selected {
      background: var(--surface-hover);
      border-color: var(--ink-strong);
    }
    .process-item--disabled {
      cursor: not-allowed;
      opacity: 0.65;
    }

    .process-item__input {
      position: absolute;
      width: 1px;
      height: 1px;
      opacity: 0;
      pointer-events: none;
    }

    .process-item__check {
      display: grid;
      place-items: center;
      width: 18px;
      height: 18px;
      flex-shrink: 0;
      margin-top: 1px;
      border: 1.5px solid #a8b4c4;
      border-radius: 4px;
      background: var(--surface);
      color: #ffffff;
      transition: all 150ms var(--easing);
    }
    .process-item__check svg {
      width: 12px;
      height: 12px;
      opacity: 0;
      transform: scale(0.7);
      transition: opacity 100ms var(--easing), transform 100ms var(--easing);
    }
    .process-item--selected .process-item__check {
      background: var(--ink-strong);
      border-color: var(--ink-strong);
    }
    .process-item--selected .process-item__check svg {
      opacity: 1;
      transform: scale(1);
    }
    .process-item__input:focus-visible + .process-item__check {
      outline: 2px solid var(--accent-ink);
      outline-offset: 3px;
    }

    .process-item__body { flex: 1; min-width: 0; }

    .process-item__name {
      font-size: 12px;
      font-weight: 500;
      line-height: 1.4;
      color: var(--ink);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .process-item__meta {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 4px;
      flex-wrap: wrap;
    }

    .code-inline {
      display: inline-block;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 11px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
      line-height: 1.5;
    }

    .version-chip {
      display: inline-flex;
      align-items: center;
      height: 18px;
      padding: 0 6px;
      background: var(--surface-soft);
      border: 1px solid var(--line-soft);
      border-radius: 4px;
      font-family: var(--font-sans);
      font-size: 10px;
      font-weight: 500;
      color: var(--muted);
      font-variant-numeric: tabular-nums;
    }

    /* ============================================================
       Status pill — dot + text, no bg
       ============================================================ */
    .status-pill {
      display: inline-flex;
      align-items: center;
      gap: 5px;
      padding: 0;
      background: transparent;
      font-size: 11px;
      font-weight: 500;
      white-space: nowrap;
    }
    .status-pill__dot {
      width: 5px;
      height: 5px;
      border-radius: 50%;
      background: currentColor;
      flex-shrink: 0;
    }
    .status-pill--warning { color: var(--warning); }

    /* ============================================================
       Form fields
       ============================================================ */
    .form-field {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .form-field__label {
      font-size: 12px;
      font-weight: 500;
      color: var(--ink);
      line-height: 1.7;
    }

    .form-field__required { color: var(--danger); margin-left: 2px; }

    .form-field__textarea {
      width: 100%;
      min-height: 88px;
      padding: 12px 14px;
      background: var(--surface);
      border: 1px solid var(--line);
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 13px;
      color: var(--ink);
      line-height: 1.7;
      outline: none;
      resize: vertical;
      transition: border-color 150ms var(--easing), box-shadow 150ms var(--easing);
    }
    .form-field__textarea::placeholder { color: #7b8798; opacity: 1; }
    .form-field__textarea:hover:not(:focus):not(:disabled) { border-color: #a8b4c4; }
    .form-field__textarea:focus {
      border-color: #334b6b;
      box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
    }
    .form-field__textarea:disabled {
      background: var(--surface-soft);
      color: var(--muted);
      cursor: not-allowed;
    }

    .form-field__error {
      margin: 0;
      font-size: 11px;
      line-height: 1.7;
      color: var(--danger);
    }

    /* ============================================================
       Buttons
       ============================================================ */
    .btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 6px;
      min-height: 40px;
      padding: 10px 20px;
      border: 1px solid transparent;
      border-radius: 7px;
      font-family: var(--font-sans);
      font-size: 12px;
      font-weight: 500;
      line-height: 1.7;
      white-space: nowrap;
      cursor: pointer;
      transition: all 150ms var(--easing);
    }
    .btn:focus-visible { outline: 2px solid var(--accent-ink); outline-offset: 3px; }
    .btn:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn--primary {
      background: var(--ink-strong);
      color: #ffffff;
    }
    .btn--primary:hover:not(:disabled) { background: var(--ink-dark); }

    .btn--secondary {
      background: var(--surface);
      color: var(--ink);
      border-color: var(--line);
    }
    .btn--secondary:hover:not(:disabled) {
      background: var(--surface-soft);
      border-color: #a8b4c4;
    }

    .btn__spinner {
      width: 14px;
      height: 14px;
      border: 2px solid currentColor;
      border-right-color: transparent;
      border-radius: 50%;
      animation: spin 0.7s linear infinite;
    }

    @media (max-width: 600px) {
      .modal-overlay { padding: 0; align-items: flex-end; }
      .modal {
        width: 100%;
        max-height: 92dvh;
        border-radius: 16px 16px 0 0;
      }
      .modal__header, .modal__form { padding: 20px; }
      .modal__footer { padding: 16px 20px 20px; }
      .modal__footer .btn { flex: 1; justify-content: center; }
    }

    @media (prefers-reduced-motion: reduce) {
      *, *::before, *::after {
        transition-duration: 0.01ms !important;
        animation-duration: 0.01ms !important;
      }
    }
  `],
})
export class ProcessGrantModalComponent implements OnInit {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);

  readonly currentGrantedProcessIds = input.required<readonly string[]>();
  readonly submitting = input<boolean>(false);

  readonly submit = output<SubmitPayload>();
  readonly cancel = output<void>();

  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly options = signal<ProcessOption[]>([]);
  protected readonly selectedIds = signal<ReadonlySet<string>>(new Set());
  protected readonly reason = signal('');
  protected readonly reasonError = signal<string | null>(null);

  protected readonly selectedCount = computed(() => this.selectedIds().size);

  protected readonly hasChanged = computed(() => {
    const current = new Set(this.currentGrantedProcessIds());
    const next = this.selectedIds();
    if (current.size !== next.size) return true;
    for (const id of next) {
      if (!current.has(id)) return true;
    }
    return false;
  });

  protected readonly canSubmit = computed(
    () => this.reason().trim().length >= 10 && this.hasChanged() && !this.submitting() && !this.loading(),
  );

  ngOnInit(): void {
    this.selectedIds.set(new Set(this.currentGrantedProcessIds()));
    this.loadOptions();
  }

  private loadOptions(): void {
    this.loading.set(true);
    this.loadError.set(null);

    this.http
      .getJson<PageResponse<ProcessOption>>('/api/v1/process-definitions', {
        environment: this.env.current(),
        params: { page: 1, pageSize: 500 },
      })
      .subscribe({
        next: (res) => {
          this.options.set((res.data ?? []) as ProcessOption[]);
          this.loading.set(false);
        },
        error: () => {
          this.loadError.set('Không tải được danh sách process. Vui lòng thử lại.');
          this.loading.set(false);
        },
      });
  }

  protected isSelected(id: string): boolean {
    return this.selectedIds().has(id);
  }

  protected onToggle(id: string): void {
    this.selectedIds.update((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  protected onReasonChange(value: string): void {
    this.reason.set(value);
    if (this.reasonError()) this.reasonError.set(null);
  }

  protected onSubmit(): void {
    const trimmed = this.reason().trim();
    if (trimmed.length < 10) {
      this.reasonError.set('Lý do phải có ít nhất 10 ký tự.');
      return;
    }
    this.submit.emit({
      processDefinitionIds: Array.from(this.selectedIds()),
      reason: trimmed,
    });
  }

  protected onCancel(): void {
    this.cancel.emit();
  }

  protected onOverlayClick(event: MouseEvent): void {
    if (this.submitting()) return;
    if (event.target === event.currentTarget) {
      this.onCancel();
    }
  }
}