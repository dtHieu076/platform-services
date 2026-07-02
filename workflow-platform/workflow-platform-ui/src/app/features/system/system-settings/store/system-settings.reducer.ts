import { createReducer, on } from "@ngrx/store";
import { SystemSettingsState, initialSystemSettingsState } from "../types/system-settings.state";
import { SystemSettingsActions } from "./system-settings.action";

export const systemSettingsReducer = createReducer(
  initialSystemSettingsState,
  on(SystemSettingsActions.updateConfig, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(SystemSettingsActions.updateConfigSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    config: response,
  })),
  on(SystemSettingsActions.updateConfigFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(SystemSettingsActions.reset, () => ({
    ...initialSystemSettingsState,
  })),
);
