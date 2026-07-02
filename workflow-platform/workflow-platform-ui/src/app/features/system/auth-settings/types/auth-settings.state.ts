import { SsoTestConnectionResponse } from "../../../../core/api";

export interface AuthSettingsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  configResult: any | null;
  error: any | null;
  testStatus: "idle" | "loading" | "succeeded" | "failed";
  testResult: SsoTestConnectionResponse | null;
  testError: any | null;
}

export const initialAuthSettingsState: AuthSettingsState = {
  status: "idle",
  configResult: null,
  error: null,
  testStatus: "idle",
  testResult: null,
  testError: null,
};
