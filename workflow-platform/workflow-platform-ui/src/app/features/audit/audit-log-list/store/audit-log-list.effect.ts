import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { AuditLogListActions } from "./audit-log-list.action";
import { AuditLogService } from "../../../../core/api";

@Injectable()
export class AuditLogListEffects {
  constructor(
    private actions$: Actions,
    private auditLogService: AuditLogService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuditLogListActions.loadList),
      switchMap(({ filter }) =>
        this.auditLogService.auditLogList(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.actorUserId,
          filter.action,
          filter.resourceType,
          filter.createdAfter,
          filter.createdBefore
        ).pipe(
          map((response) => AuditLogListActions.loadListSuccess({ response })),
          catchError((error) => of(AuditLogListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
