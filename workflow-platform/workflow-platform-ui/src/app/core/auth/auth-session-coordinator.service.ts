import { HttpBackend, HttpClient } from '@angular/common/http';
import { Inject, Injectable, Optional } from '@angular/core';
import { Observable, catchError, finalize, map, of, shareReplay, tap, throwError } from 'rxjs';
import { AuthenticationSessionResponse } from '../../features/audit/auth/models/authenticationSessionResponse';
import { LoginResponseMapper } from '../../features/audit/auth/mappers/login-response.mapper';
import { ApiResponse } from '../../share/contracts/http';
import { API_BASE_PATH } from '../http/api-base-path.token';
import { SessionSnapshot } from './session-user.model';
import { UserSessionService } from './user-session.service';

/**
 * Điều phối việc phục hồi và làm mới phiên xác thực.
 *
 * HttpBackend được sử dụng để request Refresh không đi qua
 * Auth Interceptor, tránh vòng lặp Refresh.
 */
@Injectable({
    providedIn: 'root'
})
export class AuthSessionCoordinatorService {
    private readonly rawHttp: HttpClient;
    private readonly basePath: string;

    private refreshRequest$: Observable<SessionSnapshot> | null = null;
    private restoreAttempted = false;

    constructor(
        backend: HttpBackend,
        private readonly session: UserSessionService,
        private readonly responseMapper: LoginResponseMapper,
        @Optional() @Inject(API_BASE_PATH) basePath?: string | string[]
    ) {
        this.rawHttp = new HttpClient(backend);

        this.basePath = Array.isArray(basePath)
            ? (basePath[0] ?? '')
            : (basePath ?? '');
    }

    hasAttemptedRestore(): boolean {
        return this.restoreAttempted;
    }

    markRestoreCompleted(): void {
        this.restoreAttempted = true;
    }

    /**
     * Gọi Backend để xoay Refresh Token và nhận Access Token mới.
     *
     * Nếu nhiều request gọi đồng thời, tất cả dùng chung một request đang chạy.
     */
    refreshSession(): Observable<SessionSnapshot> {
        if (this.refreshRequest$) {
            return this.refreshRequest$;
        }

        this.refreshRequest$ = this.rawHttp
            .post<ApiResponse<AuthenticationSessionResponse>>(
                this.url('/api/v1/auth/refresh'),
                {},
                {
                    withCredentials: true,
                    headers: {
                        Accept: 'application/json',
                        'Content-Type': 'application/json'
                    }
                }
            )
            .pipe(
                map(response => {
                    if (response.success !== true || !response.data) {
                        throw new Error(
                            response.error?.message ??
                            'Phản hồi làm mới phiên không hợp lệ.'
                        );
                    }

                    return this.responseMapper.toSession(response.data);
                }),
                tap(snapshot => {
                    this.session.saveSession(snapshot);
                    this.restoreAttempted = true;
                }),
                catchError((error: unknown) => {
                    this.session.clear();
                    this.restoreAttempted = true;

                    return throwError(() => error);
                }),
                finalize(() => {
                    this.refreshRequest$ = null;
                }),
                shareReplay({
                    bufferSize: 1,
                    refCount: false
                })
            );

        return this.refreshRequest$;
    }

    /**
     * Phục hồi phiên khi ứng dụng khởi động hoặc Guard phát hiện
     * không có Access Token trong memory.
     */
    restoreSession(): Observable<SessionSnapshot | null> {
        const currentSnapshot = this.session.snapshot();

        if (currentSnapshot && this.session.isAccessTokenValid()) {
            this.restoreAttempted = true;
            return of(currentSnapshot);
        }

        if (this.restoreAttempted) {
            return of(null);
        }

        return this.refreshSession().pipe(
            catchError(() => of(null))
        );
    }

    private url(path: string): string {
        const normalizedPath = path.startsWith('/') ? path : `/${path}`;
        return `${this.basePath}${normalizedPath}`;
    }
}