import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { OrganizationService } from '../../services/organization.service';
import { OrganizationResponse } from '../../models/organization.model';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { slugify } from '../../../../core/utils/slugify';
import { ToastService } from '../../../../share/ui/toast/toast.service';
@Component({
  selector: 'app-create-workspace-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="dialog" role="dialog" aria-modal="true" aria-labelledby="create-ws-title">
      <header class="dialog__header">
        <div>
          <h2 id="create-ws-title" class="dialog__title">Tạo workspace mới</h2>
          <p class="dialog__subtitle">Mỗi workspace sở hữu thành viên, team và môi trường riêng biệt.</p>
        </div>
        <button type="button" class="dialog__close" (click)="close()" aria-label="Đóng">×</button>
      </header>
      @if (submitError()) {
        <div class="dialog__error" role="alert">{{ submitError() }}</div>
      }
      <form class="dialog__form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <div class="field">
          <label class="field__label" for="ws-name">Tên workspace</label>
          <input
            id="ws-name"
            class="field__input"
            type="text"
            formControlName="name"
            placeholder="Ví dụ: Acme Engineering"
            (input)="onNameInput()"
            [readonly]="submitting()" />
          @if (form.controls.name.invalid && form.controls.name.touched) {
            <p class="field__error">Tên workspace cần từ 2 đến 255 ký tự.</p>
          }
        </div>
        <div class="field">
          <label class="field__label" for="ws-slug">Slug định danh</label>
          <input
            id="ws-slug"
            class="field__input field__input--mono"
            type="text"
            formControlName="slug"
            placeholder="acme-engineering"
            (input)="slugEditedManually.set(true)"
            [readonly]="submitting()" />
          <p class="field__hint">Chỉ gồm chữ thường, số và dấu gạch ngang (-).</p>
          @if (form.controls.slug.invalid && form.controls.slug.touched) {
            <p class="field__error">Slug không hợp lệ.</p>
          }
        </div>
        <footer class="dialog__actions">
          <button type="button" class="btn btn--ghost" (click)="close()" [disabled]="submitting()">Huỷ</button>
          <button type="submit" class="btn btn--primary" [disabled]="submitting()">
            {{ submitting() ? 'Đang tạo...' : 'Tạo workspace' }}
          </button>
        </footer>
      </form>
    </div>
  `,
  styles: [
    `
      :host {
        --ink: #15243b;
        --ink-strong: #14284b;
        --muted: #637083;
        --line: #dce2e9;
        --danger: #b91c1c;
        --font-sans: 'Be Vietnam Pro', sans-serif;
        --font-display: 'Playfair Display', 'Lora', Georgia, serif;
      }
      .dialog {
        width: min(460px, calc(100vw - 32px));
        background: #fff;
        border: 1px solid var(--line);
        border-radius: 16px;
        padding: 28px;
        box-shadow: 0 24px 60px rgba(21, 36, 59, 0.16);
        font-family: var(--font-sans);
        color: var(--ink);
      }
      .dialog__header {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        gap: 12px;
        margin-bottom: 20px;
      }
      .dialog__title {
        margin: 0 0 4px;
        font-family: var(--font-display);
        font-size: 22px;
        font-weight: 500;
      }
      .dialog__subtitle {
        margin: 0;
        font-size: 12px;
        color: var(--muted);
        line-height: 1.5;
      }
      .dialog__close {
        border: 0;
        background: transparent;
        color: var(--muted);
        font-size: 20px;
        line-height: 1;
        cursor: pointer;
        padding: 4px 8px;
        border-radius: 6px;
      }
      .dialog__close:hover {
        background: #f3f5f8;
        color: var(--ink);
      }
      .dialog__error {
        margin-bottom: 16px;
        padding: 10px 12px;
        border-radius: 8px;
        background: #fef2f2;
        border: 1px solid #f0caca;
        color: var(--danger);
        font-size: 12px;
      }
      .dialog__form {
        display: flex;
        flex-direction: column;
        gap: 16px;
      }
      .field {
        display: flex;
        flex-direction: column;
        gap: 6px;
      }
      .field__label {
        font-size: 12px;
        font-weight: 500;
        color: var(--ink);
      }
      .field__input {
        height: 40px;
        padding: 0 12px;
        border: 1px solid var(--line);
        border-radius: 7px;
        font: 400 13px/1.5 var(--font-sans);
        color: var(--ink);
        outline: none;
      }
      .field__input--mono {
        font-family: 'SFMono-Regular', Menlo, monospace;
      }
      .field__input:focus {
        border-color: #334b6b;
        box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
      }
      .field__hint {
        margin: 0;
        font-size: 11px;
        color: var(--muted);
      }
      .field__error {
        margin: 0;
        font-size: 11px;
        color: var(--danger);
      }
      .dialog__actions {
        display: flex;
        justify-content: flex-end;
        gap: 8px;
        margin-top: 8px;
      }
      .btn {
        height: 40px;
        padding: 0 18px;
        border: 1px solid transparent;
        border-radius: 7px;
        font: 600 12px/1 var(--font-sans);
        cursor: pointer;
      }
      .btn:disabled {
        opacity: 0.55;
        cursor: not-allowed;
      }
      .btn--primary {
        background: var(--ink-strong);
        color: #fff;
      }
      .btn--ghost {
        background: #fff;
        color: var(--ink);
        border-color: var(--line);
      }
    `,
  ],
})
export class CreateWorkspaceDialogComponent {
  private readonly dialogRef = inject(DialogRef<OrganizationResponse | null>);
  private readonly fb = inject(FormBuilder);
  private readonly orgApi = inject(OrganizationService);
  private readonly toast = inject(ToastService);
  readonly slugEditedManually = signal(false);
  readonly submitting = signal(false);
  readonly submitError = signal<string | null>(null);
  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(255)]],
    slug: ['', [Validators.required, Validators.pattern(/^[a-z0-9](?:[a-z0-9-]{0,62}[a-z0-9])?$/)]],
  });
  onNameInput(): void {
    if (this.slugEditedManually()) return;
    const generated = slugify(this.form.controls.name.value);
    this.form.controls.slug.setValue(generated, { emitEvent: false });
  }
  close(): void {
    this.dialogRef.close(null);
  }
  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.submitting()) return;
    const { name, slug } = this.form.getRawValue();
    this.submitting.set(true);
    this.submitError.set(null);
    this.orgApi
      .createOrganization({
        name: name.trim(),
        slug: slug.trim().toLowerCase(),
      })
      .subscribe({
        next: (res) => {
          this.submitting.set(false);
          if (res.success === true && res.data) {
            this.toast.success(`Đã tạo workspace "${res.data.name}".`);
            this.dialogRef.close(res.data);
          } else {
            this.submitError.set(res.error?.message ?? 'Không thể tạo workspace.');
          }
        },
        error: (err: unknown) => {
          this.submitting.set(false);
          const n = normalizeApiError(err);
          this.submitError.set(
            n.code === 'ORGANIZATION_SLUG_ALREADY_EXISTS' ? 'Slug này đã tồn tại, vui lòng chọn slug khác.' : n.message,
          );
        },
      });
  }
}
