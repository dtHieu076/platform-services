import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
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
import { ActivatedRoute, Router, RouterModule } from '@angular/router';

import { AuthService } from '../services/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { normalizeApiError } from '../../../../core/http/http-error.util';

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
  private readonly authService = inject(AuthService);
  private readonly formBuilder = inject(FormBuilder);

  @ViewChild('acceptFormElement') private formElement?: ElementRef<HTMLFormElement>;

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

  readonly passwordRequired = computed(() => !this.hasAccount());
  readonly submitDisabled = computed(() => this.isLoading());

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token');
    this.hasToken.set(!!token && token.trim().length > 0);
    this.applyPasswordValidators();
  }

  toggleHasAccount(): void {
    this.hasAccount.update((v) => !v);
    this.applyPasswordValidators();
  }

  togglePasswordVisibility(): void {
    this.passwordVisible.update((v) => !v);
  }

  onSubmit(): void {
    if (!this.hasToken()) return;
    const token = this.route.snapshot.queryParamMap.get('token');
    if (!token) return;

    this.submitAttempted.set(true);
    this.errorMessage.set(null);
    this.form.markAllAsTouched();

    if (this.isLoading() || this.form.invalid) {
      if (this.form.invalid) this.focusFirstInvalid();
      return;
    }

    const raw = this.form.getRawValue();

    this.isLoading.set(true);
    this.authService.authAcceptInvitation({
      token,
      password: this.hasAccount() ? '' : raw.password,
      displayName: raw.displayName.trim(),
    }).subscribe({
      next: (response) => {
        this.isLoading.set(false);
        if (response.success === true && response.data) {
          this.accountCreated.set(response.data.accountCreated);
          this.success.set(true);
        } else {
          this.errorMessage.set(
            response.error?.message ?? 'Không thể tham gia workspace. Vui lòng thử lại.',
          );
        }
      },
      error: (error: unknown) => {
        this.isLoading.set(false);
        const normalized = normalizeApiError(error);
        if (normalized.code === 'INVITATION_EXPIRED') {
          this.errorMessage.set(
            'Lời mời đã hết hạn. Vui lòng liên hệ người quản trị workspace để được mời lại.',
          );
        } else if (normalized.code === 'INVITATION_ALREADY_ACCEPTED') {
          this.errorMessage.set(
            'Lời mời này đã được sử dụng. Hãy đăng nhập nếu bạn đã có tài khoản.',
          );
        } else if (normalized.code === 'PASSWORD_REQUIRED') {
          this.errorMessage.set(
            'Vui lòng tạo mật khẩu để hoàn tất đăng ký. Nếu đã có tài khoản Nexura, hãy đánh dấu vào ô "Tôi đã có tài khoản".',
          );
        } else {
          this.errorMessage.set(normalized.message);
        }
      },
    });
  }

  goToLogin(): void {
    void this.router.navigateByUrl('/login');
  }

  private applyPasswordValidators(): void {
    const ctrl = this.form.controls.password;
    if (this.hasAccount()) {
      ctrl.clearValidators();
    } else {
      ctrl.setValidators([
        Validators.required,
        Validators.minLength(8),
        Validators.pattern(/[A-Z]/),
        Validators.pattern(/[0-9]/),
        Validators.pattern(/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]/),
      ]);
    }
    ctrl.updateValueAndValidity();
  }

  private focusFirstInvalid(): void {
    queueMicrotask(() => {
      this.formElement?.nativeElement
        .querySelector<HTMLElement>('.is-invalid')
        ?.focus();
    });
  }
}