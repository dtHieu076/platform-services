import { SystemConfigResponse } from "../../../../core/api";

export interface SystemSettingsState {
  status: "idle" | "loading" | "succeeded" | "failed";
  config: SystemConfigResponse | null;
  error: any | null;
}

export const initialSystemSettingsState: SystemSettingsState = {
  status: "idle",
  config: null,
  error: null,
};
