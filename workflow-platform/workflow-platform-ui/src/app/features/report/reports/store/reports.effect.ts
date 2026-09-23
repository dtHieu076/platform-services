import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ReportService } from '../../services/report.service';
import { ReportsActions } from './reports.action';

@Injectable()
export class ReportsEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly reportService: ReportService,
  ) {}

  loadProcessPerformance$ = createEffect(() => this.actions$.pipe(
    ofType(ReportsActions.loadProcessPerformance),
    switchMap(({ filter }) => this.reportService.processPerformance(filter).pipe(
      map(response => ReportsActions.loadProcessPerformanceSuccess({ items: response.data ?? [] })),
      catchError(error => of(ReportsActions.loadProcessPerformanceFailure({ error:normalizeApiError(error)}))),
    )),
  ));

  loadServicePerformance$ = createEffect(() => this.actions$.pipe(
    ofType(ReportsActions.loadServicePerformance),
    switchMap(({ filter }) => this.reportService.servicePerformance(filter).pipe(
      map(response => ReportsActions.loadServicePerformanceSuccess({ items: response.data ?? [] })),
      catchError(error => of(ReportsActions.loadServicePerformanceFailure({ error:normalizeApiError(error)}))),
    )),
  ));

  export$ = createEffect(() => this.actions$.pipe(
    ofType(ReportsActions.export),
    switchMap(({ request }) => this.reportService.export(request).pipe(
      map(response => ReportsActions.exportSuccess({ result: response.data ?? {} })),
      catchError(error => of(ReportsActions.exportFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
