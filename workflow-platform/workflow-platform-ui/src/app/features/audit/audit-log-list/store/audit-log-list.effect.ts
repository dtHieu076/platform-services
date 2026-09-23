import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { AuditLogService } from '../../services/audit-log.service';
import { AuditLogListActions } from './audit-log-list.action';

@Injectable()
export class AuditLogListEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly auditLogService: AuditLogService,
  ) {}

  loadList$ = createEffect(() => this.actions$.pipe(
    ofType(AuditLogListActions.loadList),
    switchMap(({ filter }) => this.auditLogService.list(filter).pipe(
      map(response => AuditLogListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
      catchError(error => of(AuditLogListActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
