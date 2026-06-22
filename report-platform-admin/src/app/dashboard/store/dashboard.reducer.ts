import { createFeature, createReducer, on } from '@ngrx/store';
import { DashboardActions } from './dashboard.actions';
import { initialDashboardState } from '../types/dashboard.state';

export const dashboardFeature = createFeature({
  name: 'dashboard',
  reducer: createReducer(
    initialDashboardState,
    on(DashboardActions.loadStats, (state) => ({ ...state, status: 'loading' as const })),
    on(DashboardActions.loadStatsSuccess, (state, { stats, recentJobs }) => ({
      ...state,
      status: 'success' as const,
      stats,
      recentJobs
    })),
    on(DashboardActions.loadStatsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error }))
  )
});
