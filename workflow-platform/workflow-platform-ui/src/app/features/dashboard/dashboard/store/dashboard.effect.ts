import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { DashboardActions } from './dashboard.action';
import { DashboardService } from '../../../../core/api';

@Injectable()
export class DashboardEffects {
  constructor(
    private actions$: Actions,
    private dashboardService: DashboardService,
  ) {}

  loadOverview$ = createEffect(() =>
    this.actions$.pipe(
      ofType(DashboardActions.loadOverview),
      switchMap(() =>
        this.dashboardService.dashboardOverview('dev').pipe(
          map((response) => DashboardActions.loadOverviewSuccess({ response: response.data! })),
          catchError((error) => of(DashboardActions.loadOverviewFailure({ error }))),
        ),
      ),
    ),
  );
}
