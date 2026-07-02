import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessInstanceHistoryActions } from './process-instance-history.action';
import { ProcessInstanceService } from '../../../../core/api';

@Injectable()
export class ProcessInstanceHistoryEffects {
  constructor(
    private actions$: Actions,
    private processInstanceService: ProcessInstanceService,
  ) {}

  loadHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceHistoryActions.loadHistory),
      switchMap(({ id }) =>
        this.processInstanceService.getHistory('dev').pipe(
          map((response) => ProcessInstanceHistoryActions.loadHistorySuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceHistoryActions.loadHistoryFailure({ error }))),
        ),
      ),
    ),
  );
}
