import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { ReportsActions } from "./reports.action";
import { ReportService } from "../../../../core/api";

@Injectable()
export class ReportsEffects {
  constructor(
    private actions$: Actions,
    private reportService: ReportService,
  ) {}

  loadProcessPerformance$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.loadProcessPerformance),
      switchMap(({ filter }) =>
        this.reportService.reportProcessPerformance(
          "dev",
          filter.processDefinitionId,
          filter.from,
          filter.to
        ).pipe(
          map((response) => ReportsActions.loadProcessPerformanceSuccess({ response })),
          catchError((error) => of(ReportsActions.loadProcessPerformanceFailure({ error }))),
        ),
      ),
    ),
  );

  loadServicePerformance$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.loadServicePerformance),
      switchMap(({ filter }) =>
        this.reportService.reportServicePerformance(
          "dev",
          filter.from,
          filter.to
        ).pipe(
          map((response) => ReportsActions.loadServicePerformanceSuccess({ response })),
          catchError((error) => of(ReportsActions.loadServicePerformanceFailure({ error }))),
        ),
      ),
    ),
  );

  export$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ReportsActions.export),
      switchMap(({ request }) =>
        this.reportService.reportExport("dev", request).pipe(
          map((response) => ReportsActions.exportSuccess({ response: response.data! })),
          catchError((error) => of(ReportsActions.exportFailure({ error }))),
        ),
      ),
    ),
  );
}
