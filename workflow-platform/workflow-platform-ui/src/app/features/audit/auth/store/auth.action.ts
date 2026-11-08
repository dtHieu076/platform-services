import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { AvailableOrganization, SessionUser } from '../../../../core/auth/session-user.model';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { LoginRequest } from '../models';

export const AuthActions = createActionGroup({
  source: 'Auth',
  events: {
    'Restore Session Success': props<{
      currentUser: SessionUser;
      accessTokenExpiresAt: string;
      availableOrganizations: readonly AvailableOrganization[];
    }>(),
    'Restore Session Failure': props<{ error: ApplicationError | null }>(),

    Login: props<{ request: LoginRequest }>(),
    'Login Success': props<{
      currentUser: SessionUser;
      accessTokenExpiresAt: string;
      availableOrganizations: readonly AvailableOrganization[];
    }>(),
    'Login Failure': props<{ error: ApplicationError }>(),

    'Refresh Session Success': props<{
      currentUser: SessionUser;
      accessTokenExpiresAt: string;
      availableOrganizations: readonly AvailableOrganization[];
    }>(),

    'Switch Organization': props<{ organizationId: string }>(),
    'Switch Organization Success': props<{
      currentUser: SessionUser;
      accessTokenExpiresAt: string;
      availableOrganizations: readonly AvailableOrganization[];
    }>(),
    'Switch Organization Failure': props<{ error: ApplicationError }>(),

    Logout: emptyProps(),
    'Logout Success': emptyProps(),
    'Logout Failure': props<{ error: ApplicationError }>(),

    'Clear Session': emptyProps(),

    'Google Login': props<{ idToken: string }>(),
    'Google Login Success': props<{
      currentUser: SessionUser;
      accessTokenExpiresAt: string;
      availableOrganizations: readonly AvailableOrganization[];
    }>(),
    'Google Login Failure': props<{ error: ApplicationError }>(),
  },
});
