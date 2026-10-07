import {
    HttpErrorResponse,
    HttpHeaders,
    HttpInterceptorFn,
    HttpRequest
} from '@angular/common/http';
import { inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { catchError, switchMap, throwError } from 'rxjs';

import { AuthActions } from '../../features/audit/auth/store/auth.action';
import { EnvContextService } from '../context/env-context.service';
import { AuthNavigationService } from './auth-navigation.service';
import { AuthSessionCoordinatorService } from './auth-session-coordinator.service';
import { UserSessionService } from './user-session.service';

const LOGIN_ENDPOINT = '/api/v1/auth/login';
const REFRESH_ENDPOINT = '/api/v1/auth/refresh';
const LOGOUT_ENDPOINT = '/api/v1/auth/logout';
const RETRY_HEADER = 'X-Authentication-Retry';

/**
 * Interceptor tự động thêm Header chung (Authorization, Environment, Accept)
 * và tự động thực hiện refresh token khi gặp lỗi 401 Unauthorized.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
    const session = inject(UserSessionService);
    const environment = inject(EnvContextService);
    const coordinator = inject(AuthSessionCoordinatorService);
    const navigation = inject(AuthNavigationService);
    const store = inject(Store);

    const isLogin = request.url.includes(LOGIN_ENDPOINT);
    const isRefresh = request.url.includes(REFRESH_ENDPOINT);
    const isLogout = request.url.includes(LOGOUT_ENDPOINT);

    const authenticationRequest = isLogin || isRefresh;

    let outgoingRequest = addCommonHeaders(
        request,
        environment.current(),
        authenticationRequest ? null : session.readAccessToken()
    );

    return next(outgoingRequest).pipe(
        catchError((error: unknown) => {
            const alreadyRetried = outgoingRequest.headers.has(RETRY_HEADER);

            const refreshAllowed =
                error instanceof HttpErrorResponse &&
                error.status === 401 &&
                !isLogin &&
                !isRefresh &&
                !isLogout &&
                !alreadyRetried;

            if (!refreshAllowed) {
                return throwError(() => error);
            }

            return coordinator.refreshSession().pipe(
                switchMap(snapshot => {
                    store.dispatch(
                        AuthActions.refreshSessionSuccess({
                            currentUser: snapshot.currentUser,
                            accessTokenExpiresAt: snapshot.accessTokenExpiresAt
                        })
                    );

                    const markedRequest = addCommonHeaders(
                        request,
                        environment.current(),
                        snapshot.accessToken
                    ).clone({
                        headers: addCommonHeaders(
                            request,
                            environment.current(),
                            snapshot.accessToken
                        ).headers.set(RETRY_HEADER, 'true')
                    });

                    /*
                     * Marker chỉ được dùng để ngăn retry lặp
                     * trong chuỗi interceptor hiện tại.
                     */
                    outgoingRequest = markedRequest;

                    return next(markedRequest);
                }),
                catchError((refreshError: unknown) => {
                    session.clear();
                    coordinator.markRestoreCompleted();

                    store.dispatch(AuthActions.clearSession());

                    void navigation.navigateToLogin();

                    return throwError(() => refreshError);
                })
            );
        })
    );
};

/**
 * Hàm helper gắn các header mặc định vào request outbound.
 */
function addCommonHeaders(
    request: HttpRequest<unknown>,
    environment: string,
    accessToken: string | null
): HttpRequest<unknown> {
    let headers: HttpHeaders = request.headers;

    if (!headers.has('X-Environment')) {
        headers = headers.set('X-Environment', environment);
    }

    if (!headers.has('Accept')) {
        headers = headers.set('Accept', 'application/json');
    }

    if (accessToken) {
        headers = headers.set('Authorization', `Bearer ${accessToken}`);
    }

    return request.clone({
        headers
    });
}