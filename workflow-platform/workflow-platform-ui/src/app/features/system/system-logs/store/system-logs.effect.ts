import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { SystemLogService } from '../services/system-log.service';
import { SystemLogsActions } from './system-logs.action';

@Injectable()
export class SystemLogsEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly systemLogService: SystemLogService,
  ) {}

  loadList$ = createEffect(() => this.actions$.pipe(
    ofType(SystemLogsActions.loadList),
    switchMap(({ filter }) => this.systemLogService.list(filter).pipe(
      map(response => SystemLogsActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
      catchError(error => of(SystemLogsActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
