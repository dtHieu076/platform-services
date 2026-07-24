// src/app/features/auth/store/auth.effect.ts

import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { catchError, map, switchMap, tap } from 'rxjs/operators';
import { AuthActions } from './auth.action';
import { AuthService as ApiAuthService, ApiResponseLoginResponse, LoginResponse } from '../../../core/api';

@Injectable()
export class AuthEffects {
    private readonly actions$ = inject(Actions);
    private readonly apiAuthService = inject(ApiAuthService);
    private readonly router = inject(Router);

    login$ = createEffect(() =>
        this.actions$.pipe(
            ofType(AuthActions.login),
            switchMap(({ request }) => {
                console.log('Login request:', request);

                return this.apiAuthService.authLogin(
                    request,
                    'body',
                    false,
                    {
                        // Ép kiểu 'as any' để tránh lỗi biên dịch TypeScript nghiêm ngặt từ file API tự sinh
                        httpHeaderAccept: 'application/json' as any,
                        context: undefined,
                        transferCache: true
                    }
                ).pipe(
                    map((response: ApiResponseLoginResponse) => {
                        console.log('API Response:', response);

                        if (response.success && response.data) {
                            const rawData = response.data as any;

                            const loginData: LoginResponse = {
                                token: rawData.token,
                                userId: rawData.user_id,
                                email: rawData.email,
                                displayName: rawData.display_name,
                                roles: rawData.roles ? new Set<string>(rawData.roles) : new Set<string>()
                            };

                            console.log('Mapped loginData:', loginData);
                            return AuthActions.loginSuccess({ response: loginData });
                        }

                        return AuthActions.loginFailure({
                            error: response.error || { message: 'Không thể đăng nhập vào hệ thống' }
                        });
                    }),
                    catchError((error) => {
                        console.error('Login error:', error);

                        let errorMessage = 'Lỗi kết nối đến server';
                        if (error.error && error.error.message) {
                            errorMessage = error.error.message;
                        } else if (error.message) {
                            errorMessage = error.message;
                        }

                        return of(AuthActions.loginFailure({
                            error: { message: errorMessage }
                        }));
                    })
                );
            })
        )
    );

    loginSuccess$ = createEffect(() =>
        this.actions$.pipe(
            ofType(AuthActions.loginSuccess),
            tap(({ response }) => {
                if (response.token) {
                    localStorage.setItem('auth_token', response.token);
                    console.log('Token saved to localStorage');
                }
                this.router.navigate(['/dashboard']);
            })
        ),
        { dispatch: false }
    );

    logout$ = createEffect(() =>
        this.actions$.pipe(
            ofType(AuthActions.logout),
            tap(() => {
                localStorage.removeItem('auth_token');
                this.router.navigate(['/login']);
            })
        ),
        { dispatch: false }
    );
}