import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessInstanceDetailActions } from './process-instance-detail.action';
import { ProcessInstanceService } from '../../../../core/api';

@Injectable()
export class ProcessInstanceDetailEffects {
  constructor(
    private actions$: Actions,
    private processInstanceService: ProcessInstanceService,
  ) {}

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.loadDetail),
      switchMap(({ id, includeVariables, includeActiveElements }) =>
        this.processInstanceService.getById3(
          'dev',
          includeVariables !== false,
          includeActiveElements !== false
        ).pipe(
          map((response) => ProcessInstanceDetailActions.loadDetailSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.loadDetailFailure({ error }))),
        ),
      ),
    ),
  );

  terminate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.terminate),
      switchMap(({ id, reason, notifyActiveWorkers }) =>
        this.processInstanceService.terminate('dev', {
          reason,
          notifyActiveWorkers
        } as any).pipe(
          map((response) => ProcessInstanceDetailActions.terminateSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.terminateFailure({ error }))),
        ),
      ),
    ),
  );

  suspend$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.suspend),
      switchMap(({ id }) =>
        this.processInstanceService.suspend('dev').pipe(
          map((response) => ProcessInstanceDetailActions.suspendSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.suspendFailure({ error }))),
        ),
      ),
    ),
  );

  resume$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.resume),
      switchMap(({ id }) =>
        this.processInstanceService.resume('dev').pipe(
          map((response) => ProcessInstanceDetailActions.resumeSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.resumeFailure({ error }))),
        ),
      ),
    ),
  );

  updateVariable$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.updateVariable),
      switchMap(({ id, variableName, newValue, scopeElementInstanceKey, reason, confirm }) =>
        this.processInstanceService.updateVariable('dev', {
          variableName,
          newValue,
          scopeElementInstanceKey,
          reason,
          confirm
        }).pipe(
          map((response) => ProcessInstanceDetailActions.updateVariableSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.updateVariableFailure({ error }))),
        ),
      ),
    ),
  );

  moveToken$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceDetailActions.moveToken),
      switchMap(({ id, fromElementInstanceKey, fromElementId, toElementId, cancelCurrentToken, reason, confirm }) =>
        this.processInstanceService.moveToken('dev', {
          fromElementInstanceKey,
          fromElementId,
          toElementId,
          cancelCurrentToken,
          reason,
          confirm
        }).pipe(
          map((response) => ProcessInstanceDetailActions.moveTokenSuccess({ response: response.data! })),
          catchError((error) => of(ProcessInstanceDetailActions.moveTokenFailure({ error }))),
        ),
      ),
    ),
  );
}
