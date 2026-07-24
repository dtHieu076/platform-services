import { createReducer, on } from '@ngrx/store';
import { DashboardState, initialDashboardState } from '../types/dashboard.state';
import { DashboardActions } from './dashboard.action';

export const dashboardReducer = createReducer(
  initialDashboardState,
  on(DashboardActions.loadOverview, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(DashboardActions.loadOverviewSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    overview: response,
  })),
  on(DashboardActions.loadOverviewFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
);
