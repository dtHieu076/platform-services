import { createReducer, on } from "@ngrx/store";
import { AlertingSettingsState, initialAlertingSettingsState } from "../types/alerting-settings.state";
import { AlertingSettingsActions } from "./alerting-settings.action";

export const alertingSettingsReducer = createReducer(
  initialAlertingSettingsState,
  // Alert Rules
  on(AlertingSettingsActions.loadAlertRules, (state) => ({
    ...state,
    alertRulesStatus: "loading",
    alertRulesError: null,
  })),
  on(AlertingSettingsActions.loadAlertRulesSuccess, (state, { response }) => ({
    ...state,
    alertRulesStatus: "succeeded",
    alertRules: response.data || [],
    alertRulesPagination: response.pagination || null,
  })),
  on(AlertingSettingsActions.loadAlertRulesFailure, (state, { error }) => ({
    ...state,
    alertRulesStatus: "failed",
    alertRulesError: error,
  })),
  on(AlertingSettingsActions.createAlertRuleSuccess, (state, { response }) => ({
    ...state,
    alertRules: [response, ...(state.alertRules || [])],
  })),
  on(AlertingSettingsActions.updateAlertRuleSuccess, (state, { response }) => ({
    ...state,
    alertRules: state.alertRules.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(AlertingSettingsActions.deleteAlertRuleSuccess, (state, { id }) => ({
    ...state,
    alertRules: state.alertRules.filter((item) => item.id !== id),
  })),

  // Notification Channels
  on(AlertingSettingsActions.loadNotificationChannels, (state) => ({
    ...state,
    channelsStatus: "loading",
    channelsError: null,
  })),
  on(AlertingSettingsActions.loadNotificationChannelsSuccess, (state, { response }) => ({
    ...state,
    channelsStatus: "succeeded",
    notificationChannels: response.data || [],
    channelsPagination: response.pagination || null,
  })),
  on(AlertingSettingsActions.loadNotificationChannelsFailure, (state, { error }) => ({
    ...state,
    channelsStatus: "failed",
    channelsError: error,
  })),
  on(AlertingSettingsActions.createNotificationChannelSuccess, (state, { response }) => ({
    ...state,
    notificationChannels: [response, ...(state.notificationChannels || [])],
  })),
  on(AlertingSettingsActions.testNotificationChannel, (state) => ({
    ...state,
    testStatus: "loading",
    testError: null,
  })),
  on(AlertingSettingsActions.testNotificationChannelSuccess, (state, { response }) => ({
    ...state,
    testStatus: "succeeded",
    testResult: response,
  })),
  on(AlertingSettingsActions.testNotificationChannelFailure, (state, { error }) => ({
    ...state,
    testStatus: "failed",
    testError: error,
  })),
  on(AlertingSettingsActions.reset, () => ({
    ...initialAlertingSettingsState,
  })),
);
