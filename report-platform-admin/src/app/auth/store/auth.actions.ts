import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { LoginResponse } from '../../shared/types/auth.model';

export const AuthActions = createActionGroup({
  source: 'Auth',
  events: {
    'Login': props<{ username: string; password: string }>(),
    'Login Success': props<{ response: LoginResponse }>(),
    'Login Failure': props<{ error: string }>(),
    'Logout': emptyProps()
  }
});
