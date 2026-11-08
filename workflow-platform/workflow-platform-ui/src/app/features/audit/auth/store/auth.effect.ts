import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, of, switchMap, tap } from 'rxjs';
import { AuthNavigationService } from '../../../../core/auth/auth-navigation.service';
import { AuthSessionCoordinatorService } from '../../../../core/auth/auth-session-coordinator.service';
import { UserSessionService } from '../../../../core/auth/user-session.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { RealtimeService } from '../../../../core/realtime/realtime.service';
import { LoginResponseContractError, LoginResponseMapper } from '../mappers/login-response.mapper';
import { AuthService } from '../services/auth.service';
import { AuthActions } from './auth.action';
import { EnvContextService } from '../../../../core/context/env-context.service';

@Injectable()
export class AuthEffects {
  private readonly actions$ = inject(Actions);
  private readonly authService = inject(AuthService);
  private readonly responseMapper = inject(LoginResponseMapper);
  private readonly session = inject(UserSessionService);
  private readonly coordinator = inject(AuthSessionCoordinatorService);
  private readonly navigation = inject(AuthNavigationService);
  private readonly realtime = inject(RealtimeService);
  private readonly envContext = inject(EnvContextService);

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
              availableOrganizations: snapshot.availableOrganizations,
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
            return of(AuthActions.loginFailure({ error: normalizeApiError(error) }));
          }),
        ),
      ),
    ),
  );

  readonly connectOnLogin$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.loginSuccess),
        tap(() => this.realtime.connect()),
      ),
    { dispatch: false },
  );

  readonly connectOnRestore$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.restoreSessionSuccess),
        tap(() => this.realtime.connect()),
      ),
    { dispatch: false },
  );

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

  readonly loginSuccessNavigate$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.loginSuccess),
        tap(() => {
          const snapshot = this.session.snapshot();
          if (!snapshot) return;
          if (snapshot.defaultEnvironmentName) {
            this.envContext.set(snapshot.defaultEnvironmentName);
          }

          void this.navigation.navigateAfterLogin(snapshot);
        }),
      ),
    { dispatch: false },
  );

  readonly switchOrganization$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.switchOrganization),
      switchMap(({ organizationId }) =>
        this.authService.authSwitchOrganization({ organizationId }).pipe(
          map((response) => {
            if (response.success !== true || !response.data) {
              return AuthActions.switchOrganizationFailure({
                error: {
                  code: response.error?.code ?? 'SWITCH_ORG_FAILED',
                  message: response.error?.message ?? 'Không thể chuyển sang tổ chức đã chọn.',
                  details: response.error?.details,
                },
              });
            }

            const snapshot = this.responseMapper.toSession(response.data);
            this.session.saveSession(snapshot);

            return AuthActions.switchOrganizationSuccess({
              currentUser: snapshot.currentUser,
              accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
              availableOrganizations: snapshot.availableOrganizations,
            });
          }),
          catchError((error: unknown) =>
            of(
              AuthActions.switchOrganizationFailure({
                error: normalizeApiError(error),
              }),
            ),
          ),
        ),
      ),
    ),
  );

  readonly reconnectOnSwitchOrg$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.switchOrganizationSuccess),
        tap(() => {
          this.realtime.disconnect();
          this.realtime.connect();
        }),
      ),
    { dispatch: false },
  );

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

  readonly googleLogin$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthActions.googleLogin),
      switchMap(({ idToken }) =>
        this.authService.authGoogleLogin({ idToken }).pipe(
          map((response) => {
            if (response.success !== true || !response.data) {
              return AuthActions.googleLoginFailure({
                error: { code: 'AUTH_GOOGLE_LOGIN_FAILED', message: 'Không thể đăng nhập bằng Google.' },
              });
            }
            const snapshot = this.responseMapper.toSession(response.data);
            this.session.saveSession(snapshot);
            this.coordinator.markRestoreCompleted();
            return AuthActions.googleLoginSuccess({
              currentUser: snapshot.currentUser,
              accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
              availableOrganizations: snapshot.availableOrganizations,
            });
          }),
          catchError((error: unknown) => of(AuthActions.googleLoginFailure({ error: normalizeApiError(error) }))),
        ),
      ),
    ),
  );

  readonly connectOnGoogleLogin$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.googleLoginSuccess),
        tap(() => this.realtime.connect()),
      ),
    { dispatch: false },
  );

  readonly googleLoginNavigate$ = createEffect(
    () =>
      this.actions$.pipe(
        ofType(AuthActions.googleLoginSuccess),
        tap(() => {
          const snapshot = this.session.snapshot();
          if (!snapshot) return;
          if (snapshot.defaultEnvironmentName) {
            this.envContext.set(snapshot.defaultEnvironmentName);
          }

          void this.navigation.navigateAfterLogin(snapshot);
        }),
      ),
    { dispatch: false },
  );
}
