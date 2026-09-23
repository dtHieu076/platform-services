import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { DashboardService } from '../../services/dashboard.service';
import { DashboardActions } from './dashboard.action';

@Injectable()
export class DashboardEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly dashboardService: DashboardService,
  ) {}

  loadOverview$ = createEffect(() => this.actions$.pipe(
    ofType(DashboardActions.loadOverview),
    switchMap(() => this.dashboardService.overview().pipe(
      map(response => DashboardActions.loadOverviewSuccess({ response: response.data! })),
      catchError(error => of(DashboardActions.loadOverviewFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
