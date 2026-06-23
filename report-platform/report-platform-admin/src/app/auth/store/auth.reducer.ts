import { createFeature, createReducer, on } from '@ngrx/store';
import { AuthActions } from './auth.actions';
import { initialAuthState } from '../types/auth.state';

export const authFeature = createFeature({
  name: 'auth',
  reducer: createReducer(
    initialAuthState,
    on(AuthActions.login, (state) => ({ ...state, status: 'loading' as const, error: null })),
    on(AuthActions.loginSuccess, (state, { response }) => ({ ...state, status: 'success' as const, user: response.adminUser })),
    on(AuthActions.loginFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(AuthActions.logout, () => initialAuthState)
  )
});
