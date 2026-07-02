import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  AlertRuleResponse,
  CreateAlertRuleRequest,
  CreateNotificationChannelRequest,
  NotificationChannelResponse,
  PageResponseAlertRuleResponse,
  PageResponseNotificationChannelResponse
} from "../../../../core/api";

export const AlertingSettingsActions = createActionGroup({
  source: "AlertingSettings",
  events: {
    // Alert Rules
    "Load Alert Rules": emptyProps(),
    "Load Alert Rules Success": props<{ response: PageResponseAlertRuleResponse }>(),
    "Load Alert Rules Failure": props<{ error: any }>(),
    "Create Alert Rule": props<{ request: CreateAlertRuleRequest }>(),
    "Create Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Create Alert Rule Failure": props<{ error: any }>(),
    "Update Alert Rule": props<{ id: string; request: CreateAlertRuleRequest }>(),
    "Update Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Update Alert Rule Failure": props<{ error: any }>(),
    "Delete Alert Rule": props<{ id: string }>(),
    "Delete Alert Rule Success": props<{ id: string }>(),
    "Delete Alert Rule Failure": props<{ error: any }>(),

    // Notification Channels
    "Load Notification Channels": emptyProps(),
    "Load Notification Channels Success": props<{ response: PageResponseNotificationChannelResponse }>(),
    "Load Notification Channels Failure": props<{ error: any }>(),
    "Create Notification Channel": props<{ request: CreateNotificationChannelRequest }>(),
    "Create Notification Channel Success": props<{ response: NotificationChannelResponse }>(),
    "Create Notification Channel Failure": props<{ error: any }>(),
    "Test Notification Channel": props<{ id: string }>(),
    "Test Notification Channel Success": props<{ response: any }>(),
    "Test Notification Channel Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
