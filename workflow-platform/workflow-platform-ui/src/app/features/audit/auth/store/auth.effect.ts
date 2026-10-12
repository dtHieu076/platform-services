import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, of, switchMap, tap } from 'rxjs';

import { AuthNavigationService } from '../../../../core/auth/auth-navigation.service';
import { AuthSessionCoordinatorService } from '../../../../core/auth/auth-session-coordinator.service';
import { UserSessionService } from '../../../../core/auth/user-session.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { LoginResponseContractError, LoginResponseMapper } from '../mappers/login-response.mapper';
import { AuthService } from '../services/auth.service';
import { AuthActions } from './auth.action';
import { RealtimeService } from '../../../../core/realtime/realtime.service';

@Injectable()
export class AuthEffects {
  private readonly actions$ = inject(Actions);
  private readonly authService = inject(AuthService);
  private readonly responseMapper = inject(LoginResponseMapper);
  private readonly session = inject(UserSessionService);
  private readonly coordinator = inject(AuthSessionCoordinatorService);
  private readonly navigation = inject(AuthNavigationService);
  private readonly realtime = inject(RealtimeService);

  // ============================================================
  // LOGIN
  // ============================================================
  readonly login$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.login),
      switchMap(({ request }) =>
        this.authService.authLogin(request).pipe(
          map((response) => {
            if (response.success !== true || !response.data) {
              return AuthActions.loginFailure({
                error: {
                  code: response.error?.code ?? 'AUTH_LOGIN_FAILED',
                  message: response.error?.message ?? 'Không thể đăng nhập vào hệ thống.',
                  details: response.error?.details,
                },
              });
            }

            const snapshot = this.responseMapper.toSession(response.data);
            this.session.saveSession(snapshot);
            this.coordinator.markRestoreCompleted();

            return AuthActions.loginSuccess({
              currentUser: snapshot.currentUser,
              accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
            });
          }),
          catchError((error: unknown) => {
            if (error instanceof LoginResponseContractError) {
              return of(
                AuthActions.loginFailure({
                  error: { code: error.code, message: error.message },
                }),
              );
            }

            return of(
              AuthActions.loginFailure({
                error: normalizeApiError(error),
              }),
            );
          }),
        ),
      ),
    ),
  );

  /** Connect WS ngay khi login thành công. */
  readonly connectOnLogin$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.loginSuccess),
        tap(() => this.realtime.connect()),
      ),
    { dispatch: false },
  );

  /** Connect WS khi session được restore từ refresh token (F5 trang). */
  readonly connectOnRestore$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.restoreSessionSuccess),
        tap(() => this.realtime.connect()),
      ),
    { dispatch: false },
  );

  /** Force reconnect WS khi access token được rotate. */
  readonly reconnectOnTokenRefresh$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.refreshSessionSuccess),
        tap(() => {
          this.realtime.disconnect();
          this.realtime.connect();
        }),
      ),
    { dispatch: false },
  );

  /** Điều hướng sau login. */
  readonly loginSuccessNavigate$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.loginSuccess),
        tap(() => {
          const snapshot = this.session.snapshot();
          if (!snapshot) return;
          void this.navigation.navigateAfterLogin(snapshot);
        }),
      ),
    { dispatch: false },
  );

  // ============================================================
  // LOGOUT
  // ============================================================

  /** Gọi API logout. */
  readonly logout$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.logout),
      switchMap(() =>
        this.authService.authLogout().pipe(
          map(() => AuthActions.logoutSuccess()),
          catchError((error: unknown) => of(AuthActions.logoutFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  /** Ngắt WS ngay khi user bấm logout — không chờ API. */
  readonly disconnectOnLogout$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.logout),
        tap(() => this.realtime.disconnect()),
      ),
    { dispatch: false },
  );

  readonly clearAfterLogout$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.logoutSuccess, AuthActions.logoutFailure),
        tap(() => {
          this.session.clear();
          this.coordinator.markRestoreCompleted();
          void this.navigation.navigateToLogin();
        }),
      ),
    { dispatch: false },
  );

  readonly clearSession$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.clearSession),
        tap(() => {
          this.session.clear();
          this.coordinator.markRestoreCompleted();
        }),
      ),
    { dispatch: false },
  );
}
