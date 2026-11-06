import {
    ChangeDetectionStrategy,
    Component,
    computed,
    ElementRef,
    inject,
    signal,
    ViewChild
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
    FormBuilder,
    ReactiveFormsModule,
    Validators
} from '@angular/forms';
import { Store } from '@ngrx/store';

import { LoginRequest } from '../models';
import { AuthActions } from '../store/auth.action';
import {
    selectAuthError,
    selectAuthStatus
} from '../store/auth.reducer';

/**
 * Component xử lý giao diện đăng nhập.
 */
@Component({
    selector: 'app-login',
    standalone: true,
    imports: [
        CommonModule,
        ReactiveFormsModule
    ],
    templateUrl: './login.component.html',
    styleUrl: './login.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class LoginComponent {
    private readonly formBuilder =
        inject(FormBuilder);

    private readonly store =
        inject(Store);

    @ViewChild('loginFormElement')
    private loginFormElement?:
        ElementRef<HTMLFormElement>;

    private readonly authStatus =
        this.store.selectSignal(selectAuthStatus);

    private readonly authError =
        this.store.selectSignal(selectAuthError);

    /**
     * Lấy năm hiện tại cho footer.
     */
    readonly currentYear = new Date().getFullYear();

    readonly submitAttempted =
        signal(false);

    readonly passwordVisible =
        signal(false);

    readonly loginForm =
        this.formBuilder.nonNullable.group({
            email: [
                '',
                [
                    Validators.required,
                    Validators.email,
                    Validators.maxLength(254)
                ]
            ],
            password: [
                '',
                [
                    Validators.required
                ]
            ]
        });

    readonly isLoading = computed(
        () => this.authStatus() === 'loading'
    );

    readonly submitDisabled = computed(
        () => this.isLoading()
    );

    /**
     * Chuẩn hóa và hiển thị thông báo lỗi công khai,
     * không đưa lỗi kỹ thuật nội bộ ra giao diện.
     */
    readonly errorMessage = computed(() => {
        const error = this.authError();

        if (!error) {
            return null;
        }

        if (error.status === 0) {
            return (
                'Không thể kết nối đến hệ thống. ' +
                'Vui lòng kiểm tra kết nối và thử lại.'
            );
        }

        if (
            error.status === 401 ||
            error.code === 'UNAUTHENTICATED'
        ) {
            return 'Email hoặc mật khẩu không chính xác.';
        }

        if (
            error.status === 429 ||
            error.code === 'TOO_MANY_REQUESTS'
        ) {
            return (
                'Tài khoản tạm thời bị khóa do đăng nhập ' +
                'sai quá nhiều lần. Vui lòng thử lại sau.'
            );
        }

        if (
            error.status === 400 ||
            error.code === 'VALIDATION_ERROR'
        ) {
            return (
                'Thông tin đăng nhập không hợp lệ. ' +
                'Vui lòng kiểm tra lại dữ liệu đã nhập.'
            );
        }

        if (
            error.code === 'AUTH_RESPONSE_INVALID'
        ) {
            return (
                'Phản hồi đăng nhập từ hệ thống ' +
                'không hợp lệ.'
            );
        }

        /*
         * Với kiến trúc mới, Access Token chỉ nằm trong memory.
         * Mã lỗi persistence cũ không còn được sử dụng.
         */
        if (
            error.status !== undefined &&
            error.status >= 500
        ) {
            return (
                'Hệ thống tạm thời không thể xử lý yêu cầu ' +
                'đăng nhập. Vui lòng thử lại.'
            );
        }

        return (
            'Không thể đăng nhập vào hệ thống. ' +
            'Vui lòng thử lại.'
        );
    });

    readonly emailInvalid = computed(() => {
        const control =
            this.loginForm.controls.email;

        return (
            control.invalid &&
            (
                control.touched ||
                this.submitAttempted()
            )
        );
    });

    readonly passwordInvalid = computed(() => {
        const control =
            this.loginForm.controls.password;

        return (
            control.invalid &&
            (
                control.touched ||
                this.submitAttempted()
            )
        );
    });

    readonly emailErrorMessage = computed(() => {
        const control =
            this.loginForm.controls.email;

        if (!this.emailInvalid()) {
            return null;
        }

        if (control.hasError('required')) {
            return 'Vui lòng nhập địa chỉ email.';
        }

        if (control.hasError('email')) {
            return (
                'Địa chỉ email không đúng định dạng.'
            );
        }

        if (control.hasError('maxlength')) {
            return (
                'Địa chỉ email không được vượt quá ' +
                '254 ký tự.'
            );
        }

        return 'Địa chỉ email không hợp lệ.';
    });

    readonly passwordErrorMessage =
        computed(() => {
            const control =
                this.loginForm.controls.password;

            if (!this.passwordInvalid()) {
                return null;
            }

            if (control.hasError('required')) {
                return 'Vui lòng nhập mật khẩu.';
            }

            return 'Mật khẩu không hợp lệ.';
        });

    /**
     * Loại bỏ khoảng trắng đầu và cuối email.
     *
     * Password không được trim hoặc biến đổi.
     */
    normalizeEmailControl(): void {
        const control =
            this.loginForm.controls.email;

        const trimmedEmail =
            control.value.trim();

        if (
            trimmedEmail !== control.value
        ) {
            control.setValue(trimmedEmail);
        }
    }

    /**
     * Bật hoặc tắt hiển thị mật khẩu.
     */
    togglePasswordVisibility(): void {
        this.passwordVisible.update(
            visible => !visible
        );
    }

    /**
     * Gửi yêu cầu đăng nhập.
     */
    onSubmit(): void {
        this.submitAttempted.set(true);

        if (this.isLoading()) {
            return;
        }

        if (this.loginForm.invalid) {
            this.loginForm.markAllAsTouched();
            this.focusFirstInvalidControl();
            return;
        }

        this.store.dispatch(
            AuthActions.login({
                request:
                    this.createLoginRequest()
            })
        );
    }

    /**
     * Tạo request gửi Backend.
     *
     * Email được chuẩn hóa.
     * Password được giữ nguyên.
     */
    private createLoginRequest():
        LoginRequest {

        const rawValue =
            this.loginForm.getRawValue();

        return {
            email: rawValue.email
                .trim()
                .toLowerCase(),
            password: rawValue.password
        };
    }

    /**
     * Đưa focus đến trường không hợp lệ đầu tiên.
     */
    private focusFirstInvalidControl():
        void {

        queueMicrotask(() => {
            const firstInvalidControl =
                this.loginFormElement
                    ?.nativeElement
                    .querySelector<HTMLElement>(
                        '.form-control.ng-invalid'
                    );

            firstInvalidControl?.focus();
        });
    }
}