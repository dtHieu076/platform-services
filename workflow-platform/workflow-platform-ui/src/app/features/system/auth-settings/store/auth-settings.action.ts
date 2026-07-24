import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { SsoConfigRequest, SsoTestConnectionResponse } from "../../../../core/api";

export const AuthSettingsActions = createActionGroup({
  source: "AuthSettings",
  events: {
    "Configure SSO": props<{ request: SsoConfigRequest }>(),
    "Configure SSO Success": props<{ response: any }>(),
    "Configure SSO Failure": props<{ error: any }>(),
    "Test Connection": props<{ request: SsoConfigRequest }>(),
    "Test Connection Success": props<{ response: SsoTestConnectionResponse }>(),
    "Test Connection Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
