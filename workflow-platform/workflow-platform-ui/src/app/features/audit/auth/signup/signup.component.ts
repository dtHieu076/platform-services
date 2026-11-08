import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  ViewChild,
} from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

import { AuthService } from '../services/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { normalizeApiError } from '../../../../core/http/http-error.util';

interface PasswordStrength {
  level: 0 | 1 | 2 | 3 | 4;
  label: string;
  color: string;
}

@Component({
  selector: 'app-signup',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule, AuthShellComponent],
  templateUrl: './signup.component.html',
  styleUrl: './signup.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SignupComponent {
  private readonly formBuilder = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  @ViewChild('signupFormElement') private formElement?: ElementRef<HTMLFormElement>;

  readonly submitAttempted = signal(false);
  readonly isLoading = signal(false);
  readonly passwordVisible = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly submitted = signal(false);
  readonly registeredEmail = signal<string | null>(null);

  readonly form = this.formBuilder.nonNullable.group({
    displayName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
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

  readonly passwordStrength = computed<PasswordStrength>(() => {
    const pwd = this.form.controls.password.value;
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
  readonly displayNameInvalid = computed(() => this.isFieldInvalid('displayName'));
  readonly emailInvalid = computed(() => this.isFieldInvalid('email'));
  readonly passwordInvalid = computed(() => this.isFieldInvalid('password'));

  readonly displayNameError = computed(() => this.errorFor('displayName'));
  readonly emailError = computed(() => this.errorFor('email'));
  readonly passwordError = computed(() => this.errorFor('password'));

  togglePasswordVisibility(): void {
    this.passwordVisible.update((v) => !v);
  }

  normalizeEmailOnBlur(): void {
    const ctrl = this.form.controls.email;
    const trimmed = ctrl.value.trim();
    if (trimmed !== ctrl.value) ctrl.setValue(trimmed);
  }

  onSubmit(): void {
    this.submitAttempted.set(true);
    this.errorMessage.set(null);

    if (this.isLoading()) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.focusFirstInvalid();
      return;
    }

    const raw = this.form.getRawValue();
    const email = raw.email.trim().toLowerCase();

    this.isLoading.set(true);
    this.authService.authRegister({
      email,
      password: raw.password,
      displayName: raw.displayName.trim(),
    }).subscribe({
      next: (response) => {
        this.isLoading.set(false);
        if (response.success !== true || !response.data) {
          this.errorMessage.set(
            response.error?.message ?? 'Không thể tạo tài khoản. Vui lòng thử lại.',
          );
          return;
        }
        this.registeredEmail.set(email);
        this.submitted.set(true);
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        const normalized = normalizeApiError(error);
        if (normalized.code === 'EMAIL_ALREADY_EXISTS') {
          this.errorMessage.set(
            'Email này đã được đăng ký. Hãy đăng nhập hoặc sử dụng email khác.',
          );
        } else if (normalized.code === 'PASSWORD_POLICY_VIOLATION') {
          this.errorMessage.set(
            'Mật khẩu chưa đủ mạnh. Vui lòng dùng ít nhất 8 ký tự, gồm chữ hoa, số và ký tự đặc biệt.',
          );
        } else {
          this.errorMessage.set(normalized.message);
        }
      },
    });
  }

  private isFieldInvalid(name: 'displayName' | 'email' | 'password'): boolean {
    const ctrl = this.form.controls[name];
    return ctrl.invalid && (ctrl.touched || this.submitAttempted());
  }

  private errorFor(name: 'displayName' | 'email' | 'password'): string | null {
    if (!this.isFieldInvalid(name)) return null;
    const ctrl = this.form.controls[name];
    if (ctrl.hasError('required')) {
      return name === 'displayName' ? 'Vui lòng nhập tên hiển thị.'
        : name === 'email' ? 'Vui lòng nhập địa chỉ email.'
        : 'Vui lòng tạo mật khẩu.';
    }
    if (ctrl.hasError('email')) return 'Địa chỉ email không đúng định dạng.';
    if (ctrl.hasError('maxlength')) return 'Trường này quá dài.';
    if (ctrl.hasError('minlength')) return name === 'password'
      ? 'Mật khẩu phải có ít nhất 8 ký tự.' : 'Tên hiển thị quá ngắn.';
    if (ctrl.hasError('pattern')) {
      if (!/[A-Z]/.test(ctrl.value)) return 'Mật khẩu cần ít nhất 1 chữ in hoa.';
      if (!/[0-9]/.test(ctrl.value)) return 'Mật khẩu cần ít nhất 1 chữ số.';
      return 'Mật khẩu cần ít nhất 1 ký tự đặc biệt.';
    }
    return 'Giá trị không hợp lệ.';
  }

  private focusFirstInvalid(): void {
    queueMicrotask(() => {
      this.formElement?.nativeElement
        .querySelector<HTMLElement>('.is-invalid')
        ?.focus();
    });
  }
}