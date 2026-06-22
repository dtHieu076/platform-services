import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { DashboardService } from '../services/dashboard.service';
import { DashboardActions } from './dashboard.actions';
import { catchError, map, mergeMap, of } from 'rxjs';

@Injectable()
export class DashboardEffects {
  private actions$ = inject(Actions);
  private dashboardService = inject(DashboardService);

  loadStats$ = createEffect(() =>
    this.actions$.pipe(
      ofType(DashboardActions.loadStats),
      mergeMap(() =>
        this.dashboardService.getDashboardData().pipe(
          map(res => DashboardActions.loadStatsSuccess({ stats: res.stats, recentJobs: res.recentJobs })),
          catchError(err => of(DashboardActions.loadStatsFailure({ error: err.message || 'Failed to fetch dashboard data' })))
        )
      )
    )
  );
}
