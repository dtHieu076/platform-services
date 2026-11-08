import {
    AfterViewInit,
    ChangeDetectionStrategy,
    Component,
    computed,
    ElementRef,
    inject,
    NgZone,
    OnDestroy,
    signal,
    ViewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Store } from '@ngrx/store';
import { LoginRequest } from '../models';
import { AuthActions } from '../store/auth.action';
import { selectAuthError, selectAuthStatus } from '../store/auth.reducer';
import { GOOGLE_CLIENT_ID } from '../../../../core/auth/google.config';

declare const google: any;

/**
 * Component xử lý giao diện đăng nhập.
 */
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

    @ViewChild('loginFormElement')
    private loginFormElement?: ElementRef<HTMLFormElement>;

    @ViewChild('googleBtnContainer', { static: false })
    private googleBtnContainer?: ElementRef<HTMLDivElement>;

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

        if (!error) {
            return null;
        }
        if (error.status === 0) {
            return 'Không thể kết nối đến hệ thống. ' + 'Vui lòng kiểm tra kết nối và thử lại.';
        }
        if (error.status === 401 || error.code === 'UNAUTHENTICATED') {
            return 'Email hoặc mật khẩu không chính xác.';
        }
        if (error.status === 429 || error.code === 'TOO_MANY_REQUESTS') {
            return 'Tài khoản tạm thời bị khóa do đăng nhập ' + 'sai quá nhiều lần. Vui lòng thử lại sau.';
        }
        if (error.status === 400 || error.code === 'VALIDATION_ERROR') {
            return 'Thông tin đăng nhập không hợp lệ. ' + 'Vui lòng kiểm tra lại dữ liệu đã nhập.';
        }
        if (error.code === 'AUTH_RESPONSE_INVALID') {
            return 'Phản hồi đăng nhập từ hệ thống ' + 'không hợp lệ.';
        }
        if (error.status !== undefined && error.status >= 500) {
            return 'Hệ thống tạm thời không thể xử lý yêu cầu ' + 'đăng nhập. Vui lòng thử lại.';
        }
        return 'Không thể đăng nhập vào hệ thống. ' + 'Vui lòng thử lại.';
    });

    // ================= Lifecycle =================

    ngAfterViewInit(): void {
        this.initGoogleSignIn();
    }

    ngOnDestroy(): void {
        this.destroyed = true;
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

    // ================= Google GIS =================

    /**
     * Khởi tạo nút Google. An toàn khi component bị destroy và tạo lại
     * (ví dụ sau logout → quay lại trang login).
     *
     * Chiến lược:
     * 1. Chờ thư viện GIS sẵn sàng (script async).
     * 2. Chờ container + layout có kích thước thực (clientWidth > 0).
     * 3. Reset state GIS + xóa iframe cũ trước khi render lại.
     * 4. Render lại nút với chiều rộng bám theo container.
     * 5. Fallback: nếu GIS không render (0 children sau 800ms) → thử lại.
     */
    private initGoogleSignIn(): void {
        if (this.destroyed) return;

        // 1. Chờ thư viện GIS sẵn sàng
        if (typeof google === 'undefined' || !google.accounts?.id) {
            this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 300);
            return;
        }

        // 2. Chờ container + layout sẵn sàng
        const container = this.googleBtnContainer?.nativeElement;
        if (!container || container.clientWidth === 0) {
            this.googleInitTimer = setTimeout(() => this.initGoogleSignIn(), 100);
            return;
        }

        // 3. Reset One Tap state cũ
        try {
            if (typeof google.accounts.id.cancel === 'function') {
                google.accounts.id.cancel();
            }
        } catch {
            /* ignore */
        }

        // 4. Xóa iframe cũ trước khi render lại
        container.innerHTML = '';

        const width = Math.min(container.clientWidth, 400);

        // 5. Re-initialize callback (bám instance hiện tại)
        google.accounts.id.initialize({
            client_id: GOOGLE_CLIENT_ID,
            callback: (response: any) => this.handleGoogleCredential(response),
            auto_select: false,
            cancel_on_tap_outside: true,
        });

        // 6. Render nút GIS vào container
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

        // 7. Fallback: nếu GIS không render → thử lại
        this.googleInitTimer = setTimeout(() => {
            if (this.destroyed) return;
            if (container.children.length === 0) {
                this.initGoogleSignIn();
            }
        }, 800);
    }

    private handleGoogleCredential(response: any): void {
        if (this.destroyed) return;
        if (!response?.credential) return;

        // GIS callback chạy ngoài Angular Zone → phải bọc trong NgZone
        this.ngZone.run(() => {
            this.store.dispatch(
                AuthActions.googleLogin({ idToken: response.credential }),
            );
        });
    }

    // ================= Form validation =================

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
        if (trimmedEmail !== control.value) {
            control.setValue(trimmedEmail);
        }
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

        this.store.dispatch(
            AuthActions.login({
                request: this.createLoginRequest(),
            }),
        );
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
                this.loginFormElement?.nativeElement.querySelector<HTMLElement>(
                    '.form-control.ng-invalid',
                );
            firstInvalidControl?.focus();
        });
    }
}