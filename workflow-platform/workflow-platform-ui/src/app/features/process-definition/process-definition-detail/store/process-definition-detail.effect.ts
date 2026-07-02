import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessDefinitionDetailActions } from './process-definition-detail.action';
import { ProcessDefinitionService } from '../../../../core/api';

@Injectable()
export class ProcessDefinitionDetailEffects {
  constructor(
    private actions$: Actions,
    private processDefinitionService: ProcessDefinitionService,
  ) {}

  loadDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDetailActions.loadDetail),
      switchMap(({ id, includeBpmn, includeVersions }) =>
        this.processDefinitionService.getById4(
          'dev',
          includeBpmn || false,
          includeVersions || false
        ).pipe(
          map((response) => ProcessDefinitionDetailActions.loadDetailSuccess({ response: response.data! })),
          catchError((error) => of(ProcessDefinitionDetailActions.loadDetailFailure({ error }))),
        ),
      ),
    ),
  );
}
