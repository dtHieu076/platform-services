import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { SystemConfigResponse, UpdateSystemConfigRequest } from "../../../../core/api";

export const SystemSettingsActions = createActionGroup({
  source: "SystemSettings",
  events: {
    "Update Config": props<{ request: UpdateSystemConfigRequest }>(),
    "Update Config Success": props<{ response: SystemConfigResponse }>(),
    "Update Config Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
