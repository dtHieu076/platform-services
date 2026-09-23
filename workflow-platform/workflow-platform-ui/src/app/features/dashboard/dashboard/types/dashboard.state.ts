import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { DashboardOverviewResponse } from '../../models';

export interface DashboardState {
  status: OperationStatus;
  overview: DashboardOverviewResponse | null;
  error: ApplicationError | null;
}

export const initialDashboardState: DashboardState = {
  status: 'idle',
  overview: null,
  error: null,
};
