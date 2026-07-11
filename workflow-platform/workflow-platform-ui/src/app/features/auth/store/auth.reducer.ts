import { createReducer, on, createFeatureSelector, createSelector } from '@ngrx/store';
import { LoginResponse } from '../../../core/api';
import { AuthActions } from './auth.action';

export interface AuthState {
    status: 'idle' | 'loading' | 'succeeded' | 'failed';
    token: string | null;
    currentUser: LoginResponse | null;
    error: any | null;
}

// Khởi tạo trạng thái ban đầu bằng việc phục hồi token đã lưu trong localStorage
export const initialAuthState: AuthState = {
    status: 'idle',
    token: localStorage.getItem('auth_token'),
    currentUser: decodeTokenPayload(localStorage.getItem('auth_token')),
    error: null
};

export const authReducer = createReducer(
    initialAuthState,
    on(AuthActions.login, (state) => ({
        ...state,
        status: 'loading',
        error: null
    })),
    on(AuthActions.loginSuccess, (state, { response }) => {
        // Chuẩn hóa roles từ API (Array) thành Set thực thụ cho giống với decodeTokenPayload
        const normalizedUser: LoginResponse = {
            ...response,
            roles: response.roles ? new Set<string>(response.roles) : new Set<string>()
        };

        return {
            ...state,
            status: 'succeeded',
            token: response.token || null,
            currentUser: normalizedUser,
            error: null
        };
    }),
    on(AuthActions.loginFailure, (state, { error }) => ({
        ...state,
        status: 'failed',
        error: error
    })),
    on(AuthActions.logout, (state) => ({
        ...state,
        status: 'idle',
        token: null,
        currentUser: null,
        error: null
    }))
);

function decodeTokenPayload(token: string | null): LoginResponse | null {
    if (!token) return null;
    try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return {
            token: token,
            userId: payload.sub,
            email: payload.email,
            displayName: payload.displayName || payload.email,
            roles: payload.roles ? new Set<string>(payload.roles) : new Set<string>()
        };
    } catch {
        return null;
    }
}

// --- Selectors lấy trạng thái từ Store ---
export const selectAuthState = createFeatureSelector<AuthState>('auth');

export const selectToken = createSelector(
    selectAuthState,
    (state) => state.token
);

export const selectIsLoggedIn = createSelector(
    selectAuthState,
    (state) => state.token !== null
);

export const selectAuthStatus = createSelector(
    selectAuthState,
    (state) => state.status
);

export const selectAuthError = createSelector(
    selectAuthState,
    (state) => state.error
);