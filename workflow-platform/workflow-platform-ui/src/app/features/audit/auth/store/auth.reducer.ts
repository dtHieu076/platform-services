import { createFeatureSelector, createReducer, createSelector, on } from '@ngrx/store';
import { AvailableOrganization, SessionUser } from '../../../../core/auth/session-user.model';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { AuthActions } from './auth.action';

export type AuthStatus = 'idle' | 'loading' | 'succeeded' | 'failed';

export interface AuthState {
  readonly status: AuthStatus;
  readonly restoreCompleted: boolean;
  readonly accessTokenExpiresAt: string | null;
  readonly currentUser: SessionUser | null;
  readonly availableOrganizations: readonly AvailableOrganization[];
  readonly error: ApplicationError | null;
}

export const initialAuthState: AuthState = {
  status: 'idle',
  restoreCompleted: false,
  accessTokenExpiresAt: null,
  currentUser: null,
  availableOrganizations: [],
  error: null,
};

export const authReducer = createReducer(
  initialAuthState,

  on(
    AuthActions.restoreSessionSuccess,
    (state, { currentUser, accessTokenExpiresAt, availableOrganizations }): AuthState => ({
      ...state,
      status: 'succeeded',
      restoreCompleted: true,
      currentUser,
      accessTokenExpiresAt,
      availableOrganizations,
      error: null,
    }),
  ),

  on(AuthActions.restoreSessionFailure, (_state, { error }): AuthState => ({
    ...initialAuthState,
    status: 'idle',
    restoreCompleted: true,
    error,
  })),

  on(AuthActions.login, (state): AuthState => ({ ...state, status: 'loading', error: null })),

  on(AuthActions.loginSuccess, (state, { currentUser, accessTokenExpiresAt, availableOrganizations }): AuthState => ({
    ...state,
    status: 'succeeded',
    restoreCompleted: true,
    currentUser,
    accessTokenExpiresAt,
    availableOrganizations,
    error: null,
  })),

  on(AuthActions.loginFailure, (state, { error }): AuthState => ({
    ...state,
    status: 'failed',
    currentUser: null,
    accessTokenExpiresAt: null,
    error,
  })),

  on(
    AuthActions.refreshSessionSuccess,
    (state, { currentUser, accessTokenExpiresAt, availableOrganizations }): AuthState => ({
      ...state,
      status: 'succeeded',
      restoreCompleted: true,
      currentUser,
      accessTokenExpiresAt,
      availableOrganizations,
      error: null,
    }),
  ),

  on(AuthActions.switchOrganization, (state): AuthState => ({ ...state, status: 'loading', error: null })),

  on(
    AuthActions.switchOrganizationSuccess,
    (state, { currentUser, accessTokenExpiresAt, availableOrganizations }): AuthState => ({
      ...state,
      status: 'succeeded',
      currentUser,
      accessTokenExpiresAt,
      availableOrganizations,
      error: null,
    }),
  ),

  on(AuthActions.switchOrganizationFailure, (state, { error }): AuthState => ({
    ...state,
    status: 'failed',
    error,
  })),

  on(AuthActions.logout, (state): AuthState => ({ ...state, status: 'loading', error: null })),

  on(AuthActions.logoutSuccess, (): AuthState => ({
    ...initialAuthState,
    restoreCompleted: true,
  })),

  on(AuthActions.logoutFailure, (_state, { error }): AuthState => ({
    ...initialAuthState,
    status: 'failed',
    restoreCompleted: true,
    error,
  })),

  on(AuthActions.clearSession, (): AuthState => ({
    ...initialAuthState,
    restoreCompleted: true,
  })),

  on(AuthActions.googleLogin, (state): AuthState => ({
    ...state,
    status: 'loading',
    error: null,
  })),

  on(
    AuthActions.googleLoginSuccess,
    (state, { currentUser, accessTokenExpiresAt, availableOrganizations }): AuthState => ({
      ...state,
      status: 'succeeded',
      restoreCompleted: true,
      currentUser,
      accessTokenExpiresAt,
      availableOrganizations,
      error: null,
    }),
  ),

  on(AuthActions.googleLoginFailure, (state, { error }): AuthState => ({
    ...state,
    status: 'failed',
    currentUser: null,
    accessTokenExpiresAt: null,
    error,
  })),
);

export const selectAuthState = createFeatureSelector<AuthState>('auth');

export const selectAuthStatus = createSelector(selectAuthState, (s) => s.status);
export const selectRestoreCompleted = createSelector(selectAuthState, (s) => s.restoreCompleted);
export const selectCurrentUser = createSelector(selectAuthState, (s) => s.currentUser);
export const selectCurrentOrganizationId = createSelector(selectCurrentUser, (u) => u?.organizationId ?? null);
export const selectAvailableOrganizations = createSelector(selectAuthState, (s) => s.availableOrganizations);
export const selectAccessTokenExpiresAt = createSelector(selectAuthState, (s) => s.accessTokenExpiresAt);
export const selectAuthError = createSelector(selectAuthState, (s) => s.error);
export const selectIsLoggedIn = createSelector(selectAuthState, (s) => s.currentUser !== null);
