import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { SystemConfigResponse } from '../models';

export interface SystemSettingsState {
  status: OperationStatus;
  config: SystemConfigResponse | null;
  error: ApplicationError | null;
}

export const initialSystemSettingsState: SystemSettingsState = {
  status: "idle",
  config: null,
  error: null,
};
