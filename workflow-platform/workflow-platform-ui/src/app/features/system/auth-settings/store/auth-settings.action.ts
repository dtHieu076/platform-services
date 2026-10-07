import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
 import { SsoConfigRequest, SsoTestConnectionResponse } from '../../../audit/auth/models/index';

export const AuthSettingsActions = createActionGroup({
  source: "AuthSettings",
  events: {
    "Configure SSO": props<{ request: SsoConfigRequest }>(),
    "Configure SSO Success": props<{ response: any }>(),
    "Configure SSO Failure": props<{ error: ApplicationError }>(),
    "Test Connection": props<{ request: SsoConfigRequest }>(),
    "Test Connection Success": props<{ response: SsoTestConnectionResponse }>(),
    "Test Connection Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
