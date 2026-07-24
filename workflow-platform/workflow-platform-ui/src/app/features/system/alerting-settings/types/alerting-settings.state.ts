import {
  AlertRuleResponse,
  NotificationChannelResponse,
  Pagination
} from "../../../../core/api";

export interface AlertingSettingsState {
  // Alert Rules
  alertRulesStatus: "idle" | "loading" | "succeeded" | "failed";
  alertRules: AlertRuleResponse[];
  alertRulesPagination: Pagination | null;
  alertRulesError: any | null;

  // Notification Channels
  channelsStatus: "idle" | "loading" | "succeeded" | "failed";
  notificationChannels: NotificationChannelResponse[];
  channelsPagination: Pagination | null;
  channelsError: any | null;

  // Test
  testStatus: "idle" | "loading" | "succeeded" | "failed";
  testResult: any | null;
  testError: any | null;
}

export const initialAlertingSettingsState: AlertingSettingsState = {
  alertRulesStatus: "idle",
  alertRules: [],
  alertRulesPagination: null,
  alertRulesError: null,
  channelsStatus: "idle",
  notificationChannels: [],
  channelsPagination: null,
  channelsError: null,
  testStatus: "idle",
  testResult: null,
  testError: null,
};
