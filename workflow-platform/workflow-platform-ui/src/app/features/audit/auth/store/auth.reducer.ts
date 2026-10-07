import {
    createFeatureSelector,
    createReducer,
    createSelector,
    on
} from '@ngrx/store';

import {
    SessionUser
} from '../../../../core/auth/session-user.model';

import {
    ApplicationError
} from '../../../../core/http/http-error.util';

import {
    AuthActions
} from './auth.action';

export type AuthStatus =
    | 'idle'
    | 'loading'
    | 'succeeded'
    | 'failed';

export interface AuthState {
    readonly status: AuthStatus;
    readonly restoreCompleted:
    boolean;
    readonly accessTokenExpiresAt:
    string | null;
    readonly currentUser:
    SessionUser | null;
    readonly error:
    ApplicationError | null;
}

export const initialAuthState:
    AuthState = {
    status: 'idle',
    restoreCompleted: false,
    accessTokenExpiresAt: null,
    currentUser: null,
    error: null
};

export const authReducer =
    createReducer(
        initialAuthState,

        on(
            AuthActions
                .restoreSessionSuccess,
            (
                state,
                {
                    currentUser,
                    accessTokenExpiresAt
                }
            ): AuthState => ({
                ...state,
                status: 'succeeded',
                restoreCompleted: true,
                currentUser,
                accessTokenExpiresAt,
                error: null
            })
        ),

        on(
            AuthActions
                .restoreSessionFailure,
            (
                _state,
                { error }
            ): AuthState => ({
                ...initialAuthState,
                status: 'idle',
                restoreCompleted: true,
                error
            })
        ),

        on(
            AuthActions.login,
            (state): AuthState => ({
                ...state,
                status: 'loading',
                error: null
            })
        ),

        on(
            AuthActions.loginSuccess,
            (
                state,
                {
                    currentUser,
                    accessTokenExpiresAt
                }
            ): AuthState => ({
                ...state,
                status: 'succeeded',
                restoreCompleted: true,
                currentUser,
                accessTokenExpiresAt,
                error: null
            })
        ),

        on(
            AuthActions.loginFailure,
            (
                state,
                { error }
            ): AuthState => ({
                ...state,
                status: 'failed',
                currentUser: null,
                accessTokenExpiresAt:
                    null,
                error
            })
        ),

        on(
            AuthActions
                .refreshSessionSuccess,
            (
                state,
                {
                    currentUser,
                    accessTokenExpiresAt
                }
            ): AuthState => ({
                ...state,
                status: 'succeeded',
                restoreCompleted: true,
                currentUser,
                accessTokenExpiresAt,
                error: null
            })
        ),

        on(
            AuthActions.logout,
            (state): AuthState => ({
                ...state,
                status: 'loading',
                error: null
            })
        ),

        on(
            AuthActions.logoutSuccess,
            (): AuthState => ({
                ...initialAuthState,
                restoreCompleted: true
            })
        ),

        on(
            AuthActions.logoutFailure,
            (
                _state,
                { error }
            ): AuthState => ({
                ...initialAuthState,
                status: 'failed',
                restoreCompleted: true,
                error
            })
        ),

        on(
            AuthActions.clearSession,
            (): AuthState => ({
                ...initialAuthState,
                restoreCompleted: true
            })
        )
    );

export const selectAuthState =
    createFeatureSelector<AuthState>(
        'auth'
    );

export const selectAuthStatus =
    createSelector(
        selectAuthState,
        state => state.status
    );

export const selectRestoreCompleted =
    createSelector(
        selectAuthState,
        state =>
            state.restoreCompleted
    );

export const selectCurrentUser =
    createSelector(
        selectAuthState,
        state => state.currentUser
    );

export const selectAccessTokenExpiresAt =
    createSelector(
        selectAuthState,
        state =>
            state.accessTokenExpiresAt
    );

export const selectAuthError =
    createSelector(
        selectAuthState,
        state => state.error
    );

export const selectIsLoggedIn =
    createSelector(
        selectAuthState,
        state =>
            state.currentUser !== null
    );