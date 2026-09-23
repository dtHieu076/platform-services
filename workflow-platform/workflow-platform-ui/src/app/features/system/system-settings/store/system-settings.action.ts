import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { SystemConfigResponse, UpdateSystemConfigRequest } from '../models';

export const SystemSettingsActions = createActionGroup({
  source: "SystemSettings",
  events: {
    "Update Config": props<{ request: UpdateSystemConfigRequest }>(),
    "Update Config Success": props<{ response: SystemConfigResponse }>(),
    "Update Config Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
