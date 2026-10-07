import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { SsoTestConnectionResponse } from '../../../audit/auth/models/index';

export interface AuthSettingsState {
  status: OperationStatus;
  configResult: any | null;
  error: ApplicationError | null;
  testStatus: OperationStatus;
  testResult: SsoTestConnectionResponse | null;
  testError: ApplicationError | null;
}

export const initialAuthSettingsState: AuthSettingsState = {
  status: "idle",
  configResult: null,
  error: null,
  testStatus: "idle",
  testResult: null,
  testError: null,
};
