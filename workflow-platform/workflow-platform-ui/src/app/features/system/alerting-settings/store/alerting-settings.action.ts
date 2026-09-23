import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { AlertRuleResponse, CreateAlertRuleRequest, CreateNotificationChannelRequest, NotificationChannelResponse } from '../models';

export const AlertingSettingsActions = createActionGroup({
  source: "AlertingSettings",
  events: {
    // Alert Rules
    "Load Alert Rules": emptyProps(),
    "Load Alert Rules Success": props<{ items: Array<AlertRuleResponse>; pagination: Pagination | null }>(),
    "Load Alert Rules Failure": props<{ error: ApplicationError }>(),
    "Create Alert Rule": props<{ request: CreateAlertRuleRequest }>(),
    "Create Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Create Alert Rule Failure": props<{ error: ApplicationError }>(),
    "Update Alert Rule": props<{ id: string; request: CreateAlertRuleRequest }>(),
    "Update Alert Rule Success": props<{ response: AlertRuleResponse }>(),
    "Update Alert Rule Failure": props<{ error: ApplicationError }>(),
    "Delete Alert Rule": props<{ id: string }>(),
    "Delete Alert Rule Success": props<{ id: string }>(),
    "Delete Alert Rule Failure": props<{ error: ApplicationError }>(),

    // Notification Channels
    "Load Notification Channels": emptyProps(),
    "Load Notification Channels Success": props<{ items: Array<NotificationChannelResponse>; pagination: Pagination | null }>(),
    "Load Notification Channels Failure": props<{ error: ApplicationError }>(),
    "Create Notification Channel": props<{ request: CreateNotificationChannelRequest }>(),
    "Create Notification Channel Success": props<{ response: NotificationChannelResponse }>(),
    "Create Notification Channel Failure": props<{ error: ApplicationError }>(),
    "Test Notification Channel": props<{ id: string }>(),
    "Test Notification Channel Success": props<{ response: any }>(),
    "Test Notification Channel Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
