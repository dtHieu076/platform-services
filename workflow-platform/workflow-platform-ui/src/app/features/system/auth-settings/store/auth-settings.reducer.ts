import { createReducer, on } from "@ngrx/store";
import { AuthSettingsState, initialAuthSettingsState } from "../types/auth-settings.state";
import { AuthSettingsActions } from "./auth-settings.action";

export const authSettingsReducer = createReducer(
  initialAuthSettingsState,
  on(AuthSettingsActions.configureSSO, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(AuthSettingsActions.configureSSOSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    configResult: response,
  })),
  on(AuthSettingsActions.configureSSOFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(AuthSettingsActions.testConnection, (state) => ({
    ...state,
    testStatus: "loading",
    testError: null,
  })),
  on(AuthSettingsActions.testConnectionSuccess, (state, { response }) => ({
    ...state,
    testStatus: "succeeded",
    testResult: response,
  })),
  on(AuthSettingsActions.testConnectionFailure, (state, { error }) => ({
    ...state,
    testStatus: "failed",
    testError: error,
  })),
  on(AuthSettingsActions.reset, () => ({
    ...initialAuthSettingsState,
  })),
);
