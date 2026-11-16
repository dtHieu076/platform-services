import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  NgZone,
  OnDestroy,
  OnInit,
  ViewChild,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { Store } from '@ngrx/store';
import { AuthSessionCoordinatorService } from '../../../../core/auth/auth-session-coordinator.service';
import { GOOGLE_CLIENT_ID } from '../../../../core/auth/google.config';
import { UserSessionService } from '../../../../core/auth/user-session.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { LoginResponseMapper } from '../mappers/login-response.mapper';
import { InvitationPreviewResponse } from '../models';
import { AuthService } from '../services/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { AuthActions } from '../store/auth.action';
declare const google: any;
interface PasswordStrength {
  level: 0 | 1 | 2 | 3 | 4;
  label: string;
  color: string;
}
@Component({
  selector: 'app-accept-invitation',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule, AuthShellComponent],
  templateUrl: './accept-invitation.component.html',
  styleUrl: './accept-invitation.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AcceptInvitationComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ngZone = inject(NgZone);
  private readonly store = inject(Store);
  private readonly authService = inject(AuthService);
  private readonly responseMapper = inject(LoginResponseMapper);
  private readonly session = inject(UserSessionService);
  private readonly coordinator = inject(AuthSessionCoordinatorService);
  private readonly formBuilder = inject(FormBuilder);
  @ViewChild('acceptFormElement') private formElement?: ElementRef<HTMLFormElement>;
  @ViewChild('googleBtnContainer') private googleBtnContainer?: ElementRef<HTMLDivElement>;
  private googleInitTimer?: ReturnType<typeof setTimeout>;
  private destroyed = false;
  readonly token = signal('');
  readonly loadingPreview = signal(true);
  readonly previewError = signal<string | null>(null);
  readonly preview = signal<InvitationPreviewResponse | null>(null);
  readonly submitAttempted = signal(false);
  readonly isLoading = signal(false);
  readonly passwordVisible = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly success = signal(false);
  readonly accountCreated = signal(false);
  readonly form = this.formBuilder.nonNullable.group({
    displayName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    password: [
      '',
      [
        Validators.required,
        Validators.minLength(8),
        Validators.pattern(/[A-Z]/),
        Validators.pattern(/[0-9]/),
        Validators.pattern(/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/),
      ],
    ],
  });
  readonly passwordValue = signal('');
  readonly passwordStrength = computed<PasswordStrength>(() => {
    const pwd = this.passwordValue();
    if (!pwd) return { level: 0, label: '', color: 'transparent' };
    let score = 0;
    if (pwd.length >= 8) score++;
    if (pwd.length >= 12) score++;
    if (/[A-Z]/.test(pwd)) score++;
    if (/[0-9]/.test(pwd)) score++;
    if (/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/.test(pwd)) score++;
    if (score < 2) return { level: 1, label: 'Yếu', color: '#dc2626' };
    if (score < 3) return { level: 2, label: 'Trung bình', color: '#f59e0b' };
    if (score < 5) return { level: 3, label: 'Khá', color: '#22c55e' };
    return { level: 4, label: 'Mạnh', color: '#16a34a' };
  });
  readonly submitDisabled = computed(() => this.isLoading());
  ngOnInit(): void {
    this.form.controls.password.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((val) => this.passwordValue.set(val));
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const raw = params.get('token')?.trim() ?? '';
      this.token.set(raw);
      if (!raw) {
        this.loadingPreview.set(false);
        this.previewError.set('Đường dẫn lời mời không tồn tại hoặc thiếu mã xác thực.');
        return;
      }
      this.loadPreview(raw);
    });
  }
  ngOnDestroy(): void {
    this.destroyed = true;
    this.clearGoogleTimer();
    try {
      if (typeof google !== 'undefined' && google.accounts?.id?.cancel) {
        google.accounts.id.cancel();
      }
    } catch {
      /* ignore */
    }
  }
  togglePasswordVisibility(): void {
    this.passwordVisible.update((v) => !v);
  }
  /** Trường hợp email đã có tài khoản: chấp nhận bằng 1 nút và điều hướng đăng nhập */
  acceptExistingAccount(): void {
    const token = this.token();
    if (!token || this.isLoading()) return;
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.authService
      .authAcceptInvitation({ token })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.isLoading.set(false);
          if (response.success === true && response.data) {
            this.accountCreated.set(false);
            this.success.set(true);
            this.clearGoogleTimer();
          } else {
            this.errorMessage.set(response.error?.message ?? 'Không thể tham gia workspace.');
          }
        },
        error: (err: unknown) => {
          this.isLoading.set(false);
          this.handleAcceptError(err);
        },
      });
  }
  /** Trường hợp chưa có tài khoản và chọn tạo mật khẩu local */
  onSubmitNewPassword(): void {
    const token = this.token();
    if (!token || this.isLoading()) return;
    this.submitAttempted.set(true);
    this.errorMessage.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.focusFirstInvalid();
      return;
    }
    const raw = this.form.getRawValue();
    this.isLoading.set(true);
    this.authService
      .authAcceptInvitation({
        token,
        password: raw.password,
        displayName: raw.displayName.trim(),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.isLoading.set(false);
          if (response.success === true && response.data) {
            this.accountCreated.set(response.data.accountCreated);
            this.success.set(true);
            this.clearGoogleTimer();
          } else {
            this.errorMessage.set(response.error?.message ?? 'Không thể tham gia workspace.');
          }
        },
        error: (err: unknown) => {
          this.isLoading.set(false);
          this.handleAcceptError(err);
        },
      });
  }
  goToLogin(): void {
    void this.router.navigateByUrl('/login');
  }
  private loadPreview(token: string): void {
    this.loadingPreview.set(true);
    this.previewError.set(null);
    this.preview.set(null);
    this.authService
      .authPreviewInvitation(token)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (res) => {
          this.loadingPreview.set(false);
          if (res.success === true && res.data) {
            this.preview.set(res.data);
            queueMicrotask(() => this.initGoogleSignIn());
          } else {
            this.previewError.set(res.error?.message ?? 'Lời mời không hợp lệ.');
          }
        },
        error: (err: unknown) => {
          this.loadingPreview.set(false);
          this.previewError.set(this.mapInvitationError(err));
        },
      });
  }
  private initGoogleSignIn(): void {
    if (this.destroyed || this.success() || !this.preview()) return;
    if (typeof google === 'undefined' || !google.accounts?.id) {
      this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 300);
      return;
    }
    const container = this.googleBtnContainer?.nativeElement;
    if (!container || container.clientWidth === 0) {
      this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 100);
      return;
    }
    try {
      if (typeof google.accounts.id.cancel === 'function') {
        google.accounts.id.cancel();
      }
    } catch {
      /* ignore */
    }
    container.innerHTML = '';
    const width = Math.min(container.clientWidth, 400);
    google.accounts.id.initialize({
      client_id: GOOGLE_CLIENT_ID,
      callback: (response: any) => this.handleGoogleCredential(response),
      auto_select: false,
      cancel_on_tap_outside: true,
    });
    google.accounts.id.renderButton(container, {
      type: 'standard',
      theme: 'outline',
      size: 'large',
      text: 'continue_with',
      shape: 'rectangular',
      logo_alignment: 'left',
      width,
      locale: 'vi',
    });
  }
  private handleGoogleCredential(response: any): void {
    if (this.destroyed || !response?.credential) return;
    const token = this.token();
    if (!token) return;
    this.ngZone.run(() => {
      this.isLoading.set(true);
      this.errorMessage.set(null);
      this.authService
        .authAcceptInvitationWithGoogle({
          token,
          idToken: response.credential,
        })
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (res) => {
            this.isLoading.set(false);
            if (res.success !== true || !res.data) {
              this.errorMessage.set(res.error?.message ?? 'Không thể xác thực bằng Google.');
              return;
            }
            const snapshot = this.responseMapper.toSession(res.data);
            this.session.saveSession(snapshot);
            this.coordinator.markRestoreCompleted();
            this.clearGoogleTimer();
            this.store.dispatch(
              AuthActions.loginSuccess({
                currentUser: snapshot.currentUser,
                accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
                availableOrganizations: snapshot.availableOrganizations,
              }),
            );
          },
          error: (err: unknown) => {
            this.isLoading.set(false);
            this.handleAcceptError(err);
          },
        });
    });
  }
  private handleAcceptError(err: unknown): void {
    const normalized = normalizeApiError(err);
    const key = `${normalized.code} ${normalized.message}`;
    if (key.includes('INVITATION_EMAIL_MISMATCH')) {
      const invitedEmail = this.preview()?.email ?? '';
      this.errorMessage.set(
        `Tài khoản Google bạn vừa chọn không trùng với email được mời (${invitedEmail}). Vui lòng chọn đúng tài khoản Google.`,
      );
      return;
    }
    this.errorMessage.set(this.mapInvitationError(err));
  }
  private mapInvitationError(err: unknown): string {
    const normalized = normalizeApiError(err);
    const key = `${normalized.code} ${normalized.message}`;
    if (key.includes('INVITATION_EXPIRED')) {
      return 'Lời mời đã hết hạn. Vui lòng liên hệ quản trị viên workspace để được gửi lại.';
    }
    if (key.includes('INVITATION_REVOKED')) {
      return 'Lời mời này đã bị thu hồi bởi quản trị viên workspace.';
    }
    if (key.includes('INVITATION_ALREADY_ACCEPTED')) {
      return 'Lời mời này đã được sử dụng. Hãy đăng nhập nếu bạn đã có tài khoản.';
    }
    if (key.includes('INVITATION_TOKEN_INVALID')) {
      return 'Liên kết lời mời không hợp lệ hoặc không tồn tại.';
    }
    if (key.includes('ACCOUNT_DISABLED')) {
      return 'Tài khoản gắn với email này đang bị vô hiệu hóa.';
    }
    if (key.includes('GOOGLE_EMAIL_NOT_VERIFIED')) {
      return 'Email từ tài khoản Google chưa được xác minh.';
    }
    return normalized.message || 'Không thể tham gia workspace. Vui lòng thử lại.';
  }
  private clearGoogleTimer(): void {
    if (this.googleInitTimer) {
      clearTimeout(this.googleInitTimer);
      this.googleInitTimer = undefined;
    }
  }
  private focusFirstInvalid(): void {
    queueMicrotask(() => {
      this.formElement?.nativeElement.querySelector<HTMLElement>('.is-invalid')?.focus();
    });
  }
}
