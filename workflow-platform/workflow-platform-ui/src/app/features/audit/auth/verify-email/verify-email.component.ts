import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { normalizeApiError } from '../../../../core/http/http-error.util';
type VerifyState = 'loading' | 'success' | 'failed' | 'invalid';
@Component({
  selector: 'app-verify-email',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule, AuthShellComponent],
  template: `
    <app-auth-shell
      pageTitle="Xác minh email"
      pageSubtitle="Xác nhận địa chỉ email để kích hoạt tài khoản Nexura."
      [brandLines]="['Một bước nhỏ.', 'Một khởi đầu lớn.']">
      @switch (state()) {
        @case ('loading') {
          <div class="verify-state" role="status" aria-live="polite">
            <div class="verify-state__spinner" aria-hidden="true"></div>
            <h2>Đang xác minh email...</h2>
            <p>Vui lòng đợi trong giây lát.</p>
          </div>
        }
        @case ('success') {
          <div class="verify-state verify-state--success">
            <div class="verify-state__icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="9"></circle>
                <path d="M8 12l3 3 5-6"></path>
              </svg>
            </div>
            <h2>Email đã được xác minh</h2>
            <p>
              Tài khoản
              <strong>{{ verifiedEmail() }}</strong>
              đã sẵn sàng. Không gian làm việc cá nhân của bạn đã được khởi tạo.
            </p>
            <button class="primary-btn" type="button" (click)="goToLogin()">Đăng nhập ngay</button>
          </div>
        }
        @case ('failed') {
          <div class="verify-state verify-state--failed">
            <div class="verify-state__icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="9"></circle>
                <path d="M9 9l6 6"></path>
                <path d="M15 9l-6 6"></path>
              </svg>
            </div>
            <h2>Không thể xác minh</h2>
            <p>{{ failureReason() }}</p>
            @if (showResendForm()) {
              <ng-container *ngTemplateOutlet="resendTpl" />
            }
            <p class="link-below" style="margin-top: 24px;">
              <a routerLink="/login">Quay lại đăng nhập</a>
            </p>
          </div>
        }
        @case ('invalid') {
          <div class="verify-state verify-state--failed">
            <div class="verify-state__icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
                <circle cx="12" cy="12" r="9"></circle>
                <path d="M12 8v5"></path>
                <path d="M12 16.5h.01"></path>
              </svg>
            </div>
            <h2>Liên kết không hợp lệ</h2>
            <p>
              Đường dẫn xác minh không tồn tại hoặc thiếu mã xác thực. Bạn có thể yêu cầu gửi lại email xác minh bên
              dưới.
            </p>
            <ng-container *ngTemplateOutlet="resendTpl" />
            <p class="link-below" style="margin-top: 24px;">
              <a routerLink="/login">Quay lại đăng nhập</a>
            </p>
          </div>
        }
      }
      <ng-template #resendTpl>
        <form class="auth-form" [formGroup]="resendForm" (ngSubmit)="resend()" novalidate>
          <div class="form-field">
            <label class="form-field__label" for="verify-email">Email của bạn</label>
            <input
              id="verify-email"
              class="form-field__input"
              type="email"
              inputmode="email"
              autocomplete="email"
              maxlength="254"
              formControlName="email"
              placeholder="you@company.com"
              [readonly]="resendLoading()"
              (blur)="normalizeEmail()" />
            @if (resendForm.controls.email.invalid && resendForm.controls.email.touched) {
              <p class="form-field__error" role="alert">Vui lòng nhập địa chỉ email hợp lệ.</p>
            }
          </div>
          <button class="submit-btn" type="submit" [disabled]="resendLoading()">
            <span class="submit-btn__content" [class.submit-btn__content--hidden]="resendLoading()">Gửi lại email</span>
            @if (resendLoading()) {
              <span class="submit-btn__loading" role="status">
                <span class="submit-btn__spinner" aria-hidden="true"></span>
                <span>Đang gửi...</span>
              </span>
            }
          </button>
          @if (resendError()) {
            <p class="resend-error" role="alert">{{ resendError() }}</p>
          }
          @if (resendSuccess()) {
            <p class="resend-hint" role="status">
              Nếu email tồn tại và chưa kích hoạt, hệ thống đã gửi lại liên kết xác minh. Vui lòng kiểm tra hộp thư (kể
              cả Spam).
            </p>
          }
        </form>
      </ng-template>
    </app-auth-shell>
  `,
  styles: [
    `
      :host {
        display: block;
      }
      .verify-state {
        text-align: center;
        padding: 8px 0;
        h2 {
          margin: 0 0 12px;
          font-family: 'Playfair Display', Georgia, serif;
          font-size: 26px;
          font-weight: 500;
          line-height: 1.3;
          color: #15243b;
        }
        p {
          margin: 0 0 12px;
          color: #637083;
          font-size: 13px;
          line-height: 1.7;
          strong {
            color: #15243b;
            font-weight: 600;
          }
        }
      }
      .verify-state__icon {
        width: 64px;
        height: 64px;
        margin: 0 auto 24px;
        display: grid;
        place-items: center;
        border-radius: 16px;
        svg {
          width: 32px;
          height: 32px;
        }
      }
      .verify-state--success .verify-state__icon {
        background: #f2fbf5;
        color: #16a34a;
      }
      .verify-state--failed .verify-state__icon {
        background: #fef2f2;
        color: #dc2626;
      }
      .verify-state__spinner {
        width: 40px;
        height: 40px;
        margin: 0 auto 24px;
        border: 3px solid #dce2e9;
        border-top-color: #14284b;
        border-radius: 50%;
        animation: spin 0.8s linear infinite;
      }
      @keyframes spin {
        to {
          transform: rotate(360deg);
        }
      }
      .primary-btn {
        margin-top: 20px;
        padding: 12px 28px;
        border: 0;
        border-radius: 7px;
        background: #14284b;
        color: #fff;
        font:
          600 12px/1.7 'Be Vietnam Pro',
          sans-serif;
        cursor: pointer;
        transition: background-color 0.18s ease;
        &:hover {
          background: #1b355d;
        }
        &:focus-visible {
          outline: 2px solid #b6430e;
          outline-offset: 4px;
        }
      }
      .auth-form {
        display: flex;
        flex-direction: column;
        gap: 16px;
        margin: 24px 0 0;
        text-align: left;
      }
      .form-field {
        display: flex;
        flex-direction: column;
        gap: 8px;
      }
      .form-field__label {
        color: #15243b;
        font-size: 12px;
        font-weight: 500;
      }
      .form-field__input {
        display: block;
        width: 100%;
        height: 50px;
        padding: 0 14px;
        border: 1px solid #dce2e9;
        border-radius: 7px;
        background: #fff;
        color: #15243b;
        font:
          400 13px/1.7 'Be Vietnam Pro',
          sans-serif;
        outline: none;
        transition:
          border-color 0.18s ease,
          box-shadow 0.18s ease;
        &:focus {
          border-color: #334b6b;
          box-shadow: 0 0 0 3px rgba(51, 75, 107, 0.1);
        }
        &:read-only {
          background: #f3f5f8;
          color: #637083;
        }
      }
      .form-field__error {
        margin: 0;
        font-size: 11px;
        color: #b91c1c;
      }
      .submit-btn {
        position: relative;
        display: grid;
        place-items: center;
        width: 100%;
        min-height: 50px;
        padding: 14px 20px;
        border: 0;
        border-radius: 7px;
        background: #14284b;
        color: #fff;
        font:
          600 12px/1.7 'Be Vietnam Pro',
          sans-serif;
        cursor: pointer;
        &:hover:not(:disabled) {
          background: #1b355d;
        }
        &:disabled {
          background: #e6eaf0;
          color: #68768a;
          cursor: not-allowed;
        }
      }
      .submit-btn__content--hidden {
        visibility: hidden;
      }
      .submit-btn__loading {
        position: absolute;
        inset: 0;
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 10px;
      }
      .submit-btn__spinner {
        width: 16px;
        height: 16px;
        border: 2px solid currentColor;
        border-right-color: transparent;
        border-radius: 50%;
        animation: spin 0.7s linear infinite;
      }
      .resend-hint {
        margin: 4px 0 0;
        font-size: 12px;
        color: #16a34a;
        text-align: center;
      }
      .resend-error {
        margin: 4px 0 0;
        font-size: 12px;
        color: #b91c1c;
        text-align: center;
      }
      .link-below {
        font-size: 12px;
        a {
          color: #b6430e;
          font-weight: 500;
          text-decoration: none;
          &:hover {
            text-decoration: underline;
            text-underline-offset: 4px;
          }
        }
      }
    `,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class VerifyEmailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly authService = inject(AuthService);
  private readonly formBuilder = inject(FormBuilder);
  readonly state = signal<VerifyState>('loading');
  readonly verifiedEmail = signal<string>('');
  readonly failureReason = signal<string>('Liên kết xác minh đã hết hạn hoặc không còn hiệu lực.');
  readonly showResendForm = signal(true);
  readonly resendLoading = signal(false);
  readonly resendSuccess = signal(false);
  readonly resendError = signal<string | null>(null);
  readonly resendForm = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
  });
  ngOnInit(): void {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const token = params.get('token')?.trim() ?? '';
      if (!token) {
        this.state.set('invalid');
        return;
      }
      this.state.set('loading');
      this.verify(token);
    });
  }
  normalizeEmail(): void {
    const ctrl = this.resendForm.controls.email;
    const trimmed = ctrl.value.trim();
    if (trimmed !== ctrl.value) {
      ctrl.setValue(trimmed);
    }
  }
  resend(): void {
    this.resendForm.markAllAsTouched();
    if (this.resendForm.invalid || this.resendLoading()) return;
    this.resendLoading.set(true);
    this.resendSuccess.set(false);
    this.resendError.set(null);
    const email = this.resendForm.controls.email.value.trim().toLowerCase();
    this.authService
      .authResendVerification({ email })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.resendLoading.set(false);
          this.resendSuccess.set(true);
        },
        error: (error: unknown) => {
          this.resendLoading.set(false);
          const normalized = normalizeApiError(error);
          if (
            normalized.status === 429 ||
            normalized.code === 'TOO_MANY_REQUESTS' ||
            normalized.message === 'RESEND_VERIFICATION_RATE_LIMITED'
          ) {
            this.resendError.set('Bạn đã yêu cầu gửi lại quá nhiều lần. Vui lòng thử lại sau một giờ.');
            return;
          }
          if (normalized.status === 0) {
            this.resendError.set('Không thể kết nối đến hệ thống. Vui lòng kiểm tra mạng và thử lại.');
            return;
          }
          this.resendError.set(normalized.message || 'Không thể gửi lại email xác minh.');
        },
      });
  }
  goToLogin(): void {
    void this.router.navigateByUrl('/login');
  }
  private verify(token: string): void {
    this.authService
      .authVerifyEmail({ token })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          if (response.success === true && response.data) {
            this.verifiedEmail.set(response.data.email);
            this.state.set('success');
            return;
          }
          this.state.set('failed');
          this.failureReason.set(
            response.error?.message ?? 'Xác minh không thành công. Vui lòng yêu cầu gửi lại email.',
          );
        },
        error: (error: unknown) => {
          this.state.set('failed');
          const normalized = normalizeApiError(error);
          const key = `${normalized.code} ${normalized.message}`;
          if (key.includes('EMAIL_TOKEN_EXPIRED')) {
            this.failureReason.set('Liên kết xác minh đã hết hạn. Vui lòng yêu cầu gửi lại email bên dưới.');
          } else if (key.includes('EMAIL_TOKEN_ALREADY_USED')) {
            this.showResendForm.set(false);
            this.failureReason.set('Liên kết xác minh đã được sử dụng. Tài khoản đã kích hoạt, hãy đăng nhập ngay.');
          } else if (key.includes('EMAIL_TOKEN_INVALID')) {
            this.failureReason.set('Liên kết xác minh không hợp lệ. Vui lòng yêu cầu gửi lại email mới bên dưới.');
          } else {
            this.failureReason.set(normalized.message || 'Không thể xác minh email.');
          }
        },
      });
  }
}
