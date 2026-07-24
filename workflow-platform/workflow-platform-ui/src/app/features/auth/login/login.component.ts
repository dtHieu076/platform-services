import { Component, computed, signal, inject, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { AuthActions } from '../store/auth.action';
import { selectAuthStatus, selectAuthError } from '../store/auth.reducer';

@Component({
    selector: 'app-login',
    standalone: true,
    imports: [CommonModule, ReactiveFormsModule],
    templateUrl: './login.component.html',
    styleUrl: './login.component.scss'
})
export class LoginComponent {
    private readonly fb = inject(FormBuilder);
    private readonly store = inject(Store);

    readonly loginForm: FormGroup;

    // Lắng nghe trạng thái trực tiếp từ NgRx Store thông qua Signal
    private readonly status = this.store.selectSignal(selectAuthStatus);
    private readonly error = this.store.selectSignal(selectAuthError);

    readonly isLoading = computed(() => this.status() === 'loading');
    readonly errorMessage = computed(() => {
        const err = this.error();
        if (!err) return null;

        const backendMessage = err?.error?.error?.message ?? err?.message;
        if (backendMessage) return backendMessage;

        if (err?.status === 0) {
            return 'Không thể kết nối tới server (có thể do CORS hoặc server chưa chạy).';
        }
        return 'Đăng nhập thất bại. Vui lòng kiểm tra lại thông tin đăng nhập.';
    });

    constructor() {
        this.loginForm = this.fb.group({
            email: ['', [Validators.required, Validators.email]],
            password: ['', Validators.required]
        });

        // Thêm effect để debug
        effect(() => {
            const status = this.status();
            const error = this.error();
            console.log('Auth Status:', status);
            console.log('Auth Error:', error);
        });
    }

    onSubmit(): void {
        if (this.loginForm.valid) {
            console.log('Login form data:', this.loginForm.value);
            this.store.dispatch(AuthActions.login({ request: this.loginForm.value }));
        }
    }
}