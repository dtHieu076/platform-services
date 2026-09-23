import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { AlertRuleResponse, NotificationChannelResponse } from '../models';
import {Pagination} from '../../../../share/contracts/http';

export interface AlertingSettingsState {
  // Alert Rules
  alertRulesStatus: OperationStatus;
  alertRules: AlertRuleResponse[];
  alertRulesPagination: Pagination | null;
  alertRulesError: ApplicationError | null;

  // Notification Channels
  channelsStatus: OperationStatus;
  notificationChannels: NotificationChannelResponse[];
  channelsPagination: Pagination | null;
  channelsError: ApplicationError | null;

  // Test
  testStatus: OperationStatus;
  testResult: any | null;
  testError: ApplicationError | null;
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
