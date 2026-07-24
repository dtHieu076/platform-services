import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { SystemLogsActions } from "./system-logs.action";
import { SystemLogService } from "../../../../core/api";

@Injectable()
export class SystemLogsEffects {
  constructor(
    private actions$: Actions,
    private systemLogService: SystemLogService,
  ) { }

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SystemLogsActions.loadList),
      switchMap(({ filter }) =>
        this.systemLogService.systemLogList(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.level,
          filter.module,
          filter.search,
          filter.from,
          filter.to
        ).pipe(
          map((response) => SystemLogsActions.loadListSuccess({ response })),
          catchError((error) => of(SystemLogsActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
