import { Injectable, signal, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import {
    AuthService as ApiAuthService,
    LoginRequest,
    LoginResponse,
    ApiResponseLoginResponse
} from '../api';

@Injectable({
    providedIn: 'root'
})
export class UserSessionService {
    private readonly apiAuthService = inject(ApiAuthService);
    private readonly router = inject(Router);

    // Quản lý Token và Môi trường bằng Signal cơ bản
    readonly token = signal<string | null>(localStorage.getItem('auth_token'));
    readonly environment = signal<string>(localStorage.getItem('active_env') || 'dev');

    // Định kiểu dữ liệu chính xác cho currentUser sử dụng Interface LoginResponse sinh từ OpenAPI
    readonly currentUser = signal<LoginResponse | null>(this.decodeTokenPayload());

    // Trạng thái đăng nhập được tính toán tự động
    readonly isLoggedIn = computed(() => this.token() !== null);

    login(credentials: LoginRequest): Observable<ApiResponseLoginResponse> {
        return this.apiAuthService.authLogin(credentials).pipe(
            tap((response: ApiResponseLoginResponse) => {
                if (response.success && response.data) {
                    const loginData: LoginResponse = response.data;

                    if (loginData.token) {
                        localStorage.setItem('auth_token', loginData.token);
                        this.token.set(loginData.token);
                        this.currentUser.set(loginData);
                    }
                }
            })
        );
    }

    logout(): void {
        localStorage.removeItem('auth_token');
        this.token.set(null);
        this.currentUser.set(null);
        this.router.navigate(['/login']);
    }

    setEnvironment(env: string): void {
        localStorage.setItem('active_env', env);
        this.environment.set(env);
    }

    private decodeTokenPayload(): LoginResponse | null {
        const token = localStorage.getItem('auth_token');
        if (!token) return null;
        try {
            const payload = JSON.parse(atob(token.split('.')[1]));

            // Ánh xạ an toàn từ payload JWT ra cấu trúc LoginResponse an toàn kiểu dữ liệu
            return {
                token: token,
                userId: payload.sub,
                email: payload.email,
                displayName: payload.displayName,
                roles: payload.roles ? new Set<string>(payload.roles) : new Set<string>()
            };
        } catch {
            return null;
        }
    }
}