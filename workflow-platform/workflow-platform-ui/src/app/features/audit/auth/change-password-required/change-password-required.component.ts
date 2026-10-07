import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { AuthActions } from '../store/auth.action';

/**
 * Component hiển thị màn hình thông báo bắt buộc đổi mật khẩu.
 */
@Component({
    selector: 'app-change-password-required',
    standalone: true,
    template: `
        <main class="required-password-page">
            <section class="required-password-card" aria-labelledby="required-password-title">
                <div class="required-password-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24">
                        <rect x="4" y="10" width="16" height="11" rx="2"></rect>
                        <path d="M8 10V7a4 4 0 0 1 8 0v3"></path>
                        <path d="M12 14v3"></path>
                    </svg>
                </div>

                <h1 id="required-password-title">Yêu cầu đổi mật khẩu</h1>

                <p>
                    Tài khoản của bạn được đánh dấu phải đổi mật khẩu trước khi truy cập các chức
                    năng nghiệp vụ.
                </p>

                <p>
                    Màn hình đổi mật khẩu được triển khai trong luồng quản lý mật khẩu độc lập.
                </p>

                <button type="button" (click)="logout()">Đăng xuất</button>
            </section>
        </main>
    `,
    styles: [
        `
            :host {
                display: block;
                min-height: 100vh;
            }

            .required-password-page {
                min-height: 100vh;
                display: grid;
                place-items: center;
                padding: 24px;
                background: #f4f7fb;
            }

            .required-password-card {
                width: min(100%, 480px);
                padding: 36px;
                background: #ffffff;
                border: 1px solid #dbe3ee;
                border-radius: 16px;
                box-shadow: 0 18px 50px rgba(15, 23, 42, 0.08);
                text-align: center;
            }

            .required-password-icon {
                width: 64px;
                height: 64px;
                display: grid;
                place-items: center;
                margin: 0 auto 20px;
                border-radius: 16px;
                color: #1d4ed8;
                background: #eff6ff;
            }

            .required-password-icon svg {
                width: 32px;
                height: 32px;
                fill: none;
                stroke: currentColor;
                stroke-width: 1.8;
                stroke-linecap: round;
                stroke-linejoin: round;
            }

            h1 {
                margin: 0 0 12px;
                color: #0f172a;
                font-size: 28px;
                line-height: 1.2;
            }

            p {
                margin: 0 0 12px;
                color: #475569;
                line-height: 1.6;
            }

            button {
                width: 100%;
                margin-top: 16px;
                padding: 12px 18px;
                border: 0;
                border-radius: 10px;
                background: #1d4ed8;
                color: white;
                font: inherit;
                font-weight: 600;
                cursor: pointer;
            }

            button:hover {
                background: #1e40af;
            }

            button:focus-visible {
                outline: 3px solid rgba(59, 130, 246, 0.35);
                outline-offset: 3px;
            }
        `
    ],
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class ChangePasswordRequiredComponent {
    private readonly store = inject(Store);

    logout(): void {
        this.store.dispatch(AuthActions.logout());
    }
}