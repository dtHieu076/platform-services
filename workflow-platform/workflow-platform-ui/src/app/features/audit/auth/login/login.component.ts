import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  NgZone,
  OnDestroy,
  signal,
  ViewChild,
  computed,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Store } from '@ngrx/store';
import { LoginRequest } from '../models';
import { AuthActions } from '../store/auth.action';
import { selectAuthError, selectAuthStatus } from '../store/auth.reducer';
import { GOOGLE_CLIENT_ID } from '../../../../core/auth/google.config';
import { SplashService } from '../../../../share/components/splash-screen/splash.service';

declare const google: any;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent implements AfterViewInit, OnDestroy {
  private readonly formBuilder = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly ngZone = inject(NgZone);
  private readonly splash = inject(SplashService);

  @ViewChild('loginFormElement')
  private loginFormElement?: ElementRef<HTMLFormElement>;

  @ViewChild('googleBtnContainer', { static: false })
  private googleBtnContainer?: ElementRef<HTMLDivElement>;

  @ViewChild('brandLogo')
  private brandLogoRef?: ElementRef<SVGSVGElement>;

  private googleInitTimer?: ReturnType<typeof setTimeout>;
  private destroyed = false;

  private readonly authStatus = this.store.selectSignal(selectAuthStatus);
  private readonly authError = this.store.selectSignal(selectAuthError);
  readonly currentYear = new Date().getFullYear();
  readonly submitAttempted = signal(false);
  readonly passwordVisible = signal(false);
  readonly loginForm = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required]],
  });

  readonly isLoading = computed(() => this.authStatus() === 'loading');
  readonly submitDisabled = computed(() => this.isLoading());
  readonly errorMessage = computed(() => {
    const error = this.authError();
    if (!error) return null;
    if (error.status === 0) return 'Không thể kết nối đến hệ thống. Vui lòng kiểm tra kết nối và thử lại.';
    if (error.status === 401 || error.code === 'UNAUTHENTICATED') return 'Email hoặc mật khẩu không chính xác.';
    if (error.status === 429 || error.code === 'TOO_MANY_REQUESTS')
      return 'Tài khoản tạm thời bị khóa do đăng nhập sai quá nhiều lần. Vui lòng thử lại sau.';
    if (error.status === 400 || error.code === 'VALIDATION_ERROR')
      return 'Thông tin đăng nhập không hợp lệ. Vui lòng kiểm tra lại dữ liệu đã nhập.';
    if (error.code === 'AUTH_RESPONSE_INVALID') return 'Phản hồi đăng nhập từ hệ thống không hợp lệ.';
    if (error.status !== undefined && error.status >= 500)
      return 'Hệ thống tạm thời không thể xử lý yêu cầu đăng nhập. Vui lòng thử lại.';
    return 'Không thể đăng nhập vào hệ thống. Vui lòng thử lại.';
  });

  ngAfterViewInit(): void {
    this.splash.registerTargetLogo(this.brandLogoRef?.nativeElement ?? null);

    this.initGoogleSignIn();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.splash.registerTargetLogo(null);

    if (this.googleInitTimer) {
      clearTimeout(this.googleInitTimer);
      this.googleInitTimer = undefined;
    }

    try {
      if (typeof google !== 'undefined' && google.accounts?.id?.cancel) {
        google.accounts.id.cancel();
      }
    } catch {
      /* ignore */
    }
  }

  // ─── Google GIS ─────────────────────────────────────────────
  private initGoogleSignIn(): void {
    if (this.destroyed) return;

    // Chờ thư viện GIS sẵn sàng (script async trong index.html)
    if (typeof google === 'undefined' || !google.accounts?.id) {
      this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 300);
      return;
    }

    // Chờ container có kích thước thực (đôi khi afterViewInit chạy
    // trước khi CSS áp dụng xong)
    const container = this.googleBtnContainer?.nativeElement;
    if (!container || container.clientWidth === 0) {
      this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 100);
      return;
    }

    // Reset state GIS + xóa iframe cũ trước khi render lại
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
      text: 'signin_with',
      shape: 'rectangular',
      logo_alignment: 'left',
      width,
      locale: 'vi',
    });

    // Fallback: nếu GIS không render (0 children sau 800ms) → thử lại
    this.googleInitTimer = setTimeout(() => {
      if (this.destroyed) return;
      if (container.children.length === 0) this.initGoogleSignIn();
    }, 800);
  }

  private handleGoogleCredential(response: any): void {
    if (this.destroyed) return;
    if (!response?.credential) return;

    // GIS callback chạy ngoài Angular Zone → bọc trong NgZone
    this.ngZone.run(() => {
      this.store.dispatch(AuthActions.googleLogin({ idToken: response.credential }));
    });
  }

  // ─── Validation ─────────────────────────────────────────────
  readonly emailInvalid = computed(() => {
    const control = this.loginForm.controls.email;
    return control.invalid && (control.touched || this.submitAttempted());
  });

  readonly passwordInvalid = computed(() => {
    const control = this.loginForm.controls.password;
    return control.invalid && (control.touched || this.submitAttempted());
  });

  readonly emailErrorMessage = computed(() => {
    const control = this.loginForm.controls.email;
    if (!this.emailInvalid()) return null;
    if (control.hasError('required')) return 'Vui lòng nhập địa chỉ email.';
    if (control.hasError('email')) return 'Địa chỉ email không đúng định dạng.';
    if (control.hasError('maxlength')) return 'Địa chỉ email không được vượt quá 254 ký tự.';
    return 'Địa chỉ email không hợp lệ.';
  });

  readonly passwordErrorMessage = computed(() => {
    const control = this.loginForm.controls.password;
    if (!this.passwordInvalid()) return null;
    if (control.hasError('required')) return 'Vui lòng nhập mật khẩu.';
    return 'Mật khẩu không hợp lệ.';
  });

  normalizeEmailControl(): void {
    const control = this.loginForm.controls.email;
    const trimmedEmail = control.value.trim();
    if (trimmedEmail !== control.value) control.setValue(trimmedEmail);
  }

  togglePasswordVisibility(): void {
    this.passwordVisible.update((visible) => !visible);
  }

  onSubmit(): void {
    this.submitAttempted.set(true);
    if (this.isLoading()) return;
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      this.focusFirstInvalidControl();
      return;
    }
    this.store.dispatch(AuthActions.login({ request: this.createLoginRequest() }));
  }

  private createLoginRequest(): LoginRequest {
    const rawValue = this.loginForm.getRawValue();
    return {
      email: rawValue.email.trim().toLowerCase(),
      password: rawValue.password,
    };
  }

  private focusFirstInvalidControl(): void {
    queueMicrotask(() => {
      const firstInvalidControl =
        this.loginFormElement?.nativeElement.querySelector<HTMLElement>('.form-control.ng-invalid');
      firstInvalidControl?.focus();
    });
  }
}
