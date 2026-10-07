import {
    createActionGroup,
    emptyProps,
    props
} from '@ngrx/store';

import {
    SessionUser
} from '../../../../core/auth/session-user.model';

import {
    ApplicationError
} from '../../../../core/http/http-error.util';

import {
    LoginRequest
} from '../models';

export const AuthActions =
    createActionGroup({
        source: 'Auth',

        events: {
            'Restore Session Success':
                props<{
                    currentUser:
                    SessionUser;
                    accessTokenExpiresAt:
                    string;
                }>(),

            'Restore Session Failure':
                props<{
                    error:
                    ApplicationError |
                    null;
                }>(),

            Login:
                props<{
                    request:
                    LoginRequest;
                }>(),

            'Login Success':
                props<{
                    currentUser:
                    SessionUser;
                    accessTokenExpiresAt:
                    string;
                }>(),

            'Login Failure':
                props<{
                    error:
                    ApplicationError;
                }>(),

            'Refresh Session Success':
                props<{
                    currentUser:
                    SessionUser;
                    accessTokenExpiresAt:
                    string;
                }>(),

            Logout:
                emptyProps(),

            'Logout Success':
                emptyProps(),

            'Logout Failure':
                props<{
                    error:
                    ApplicationError;
                }>(),

            'Clear Session':
                emptyProps()
        }
    });