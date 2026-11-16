import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  computed,
  inject,
  signal,
  ViewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { normalizeApiError } from '../../../../core/http/http-error.util';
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
export class AcceptInvitationComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly authService = inject(AuthService);
  private readonly formBuilder = inject(FormBuilder);
  @ViewChild('acceptFormElement') private formElement?: ElementRef<HTMLFormElement>;
  private readonly tokenValue = signal('');
  readonly hasToken = signal(false);
  readonly submitAttempted = signal(false);
  readonly isLoading = signal(false);
  readonly passwordVisible = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly success = signal(false);
  readonly accountCreated = signal(false);
  readonly hasAccount = signal(false);
  readonly form = this.formBuilder.nonNullable.group({
    displayName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    password: [''],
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
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const token = params.get('token')?.trim() ?? '';
      this.tokenValue.set(token);
      this.hasToken.set(token.length > 0);
    });
    this.form.controls.password.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((val) => this.passwordValue.set(val));
    this.applyValidators();
  }
  setHasAccount(value: boolean): void {
    if (this.hasAccount() === value || this.isLoading()) return;
    this.hasAccount.set(value);
    this.errorMessage.set(null);
    this.submitAttempted.set(false);
    this.applyValidators();
  }
  togglePasswordVisibility(): void {
    this.passwordVisible.update((v) => !v);
  }
  onSubmit(): void {
    const token = this.tokenValue();
    if (!this.hasToken() || !token) return;
    this.submitAttempted.set(true);
    this.errorMessage.set(null);
    this.form.markAllAsTouched();
    if (this.isLoading() || this.form.invalid) {
      if (this.form.invalid) this.focusFirstInvalid();
      return;
    }
    const raw = this.form.getRawValue();
    this.isLoading.set(true);
    this.authService
      .authAcceptInvitation({
        token,
        password: this.hasAccount() ? '' : raw.password,
        displayName: this.hasAccount() ? '' : raw.displayName.trim(),
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          this.isLoading.set(false);
          if (response.success === true && response.data) {
            this.accountCreated.set(response.data.accountCreated);
            this.success.set(true);
          } else {
            this.errorMessage.set(response.error?.message ?? 'Không thể tham gia workspace. Vui lòng thử lại.');
          }
        },
        error: (error: unknown) => {
          this.isLoading.set(false);
          const normalized = normalizeApiError(error);
          const key = `${normalized.code} ${normalized.message}`;
          if (key.includes('INVITATION_EXPIRED')) {
            this.errorMessage.set('Lời mời đã hết hạn. Vui lòng liên hệ người quản trị workspace để được gửi lại.');
          } else if (key.includes('INVITATION_REVOKED')) {
            this.errorMessage.set('Lời mời này đã bị thu hồi bởi quản trị viên workspace.');
          } else if (key.includes('INVITATION_ALREADY_ACCEPTED')) {
            this.errorMessage.set('Lời mời này đã được sử dụng. Hãy đăng nhập nếu bạn đã có tài khoản.');
          } else if (key.includes('INVITATION_TOKEN_INVALID')) {
            this.errorMessage.set('Liên kết lời mời không hợp lệ hoặc không tồn tại.');
          } else if (key.includes('ACCOUNT_DISABLED')) {
            this.errorMessage.set('Tài khoản gắn với email này đang bị vô hiệu hóa.');
          } else if (key.includes('PASSWORD_REQUIRED')) {
            this.hasAccount.set(false);
            this.applyValidators();
            this.errorMessage.set('Email này chưa có tài khoản Nexura. Vui lòng nhập tên hiển thị và tạo mật khẩu.');
          } else {
            this.errorMessage.set(normalized.message || 'Không thể tham gia workspace.');
          }
        },
      });
  }
  goToLogin(): void {
    void this.router.navigateByUrl('/login');
  }
  private applyValidators(): void {
    const nameCtrl = this.form.controls.displayName;
    const passCtrl = this.form.controls.password;
    if (this.hasAccount()) {
      nameCtrl.clearValidators();
      passCtrl.clearValidators();
    } else {
      nameCtrl.setValidators([Validators.required, Validators.minLength(2), Validators.maxLength(120)]);
      passCtrl.setValidators([
        Validators.required,
        Validators.minLength(8),
        Validators.pattern(/[A-Z]/),
        Validators.pattern(/[0-9]/),
        Validators.pattern(/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/),
      ]);
    }
    nameCtrl.updateValueAndValidity();
    passCtrl.updateValueAndValidity();
  }
  private focusFirstInvalid(): void {
    queueMicrotask(() => {
      this.formElement?.nativeElement.querySelector<HTMLElement>('.is-invalid')?.focus();
    });
  }
}
