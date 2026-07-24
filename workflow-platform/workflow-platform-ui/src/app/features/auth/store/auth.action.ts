import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { LoginRequest, LoginResponse } from '../../../core/api';

export const AuthActions = createActionGroup({
    source: 'Auth',
    events: {
        'Login': props<{ request: LoginRequest }>(),
        'Login Success': props<{ response: LoginResponse }>(),
        'Login Failure': props<{ error: any }>(),
        'Logout': emptyProps(),
    }
});