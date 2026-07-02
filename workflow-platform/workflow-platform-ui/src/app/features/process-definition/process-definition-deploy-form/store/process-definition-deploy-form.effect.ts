import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessDefinitionDeployFormActions } from './process-definition-deploy-form.action';
import { ProcessDefinitionService } from '../../../../core/api';

@Injectable()
export class ProcessDefinitionDeployFormEffects {
  constructor(
    private actions$: Actions,
    private processDefinitionService: ProcessDefinitionService,
  ) {}

  deploy$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.deploy),
      switchMap(({ file, request }) => {
        const blob = new Blob([file], { type: 'application/octet-stream' });
        return this.processDefinitionService.deploy('dev', blob).pipe(
          map((response) => ProcessDefinitionDeployFormActions.deploySuccess({ response: response.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.deployFailure({ error }))),
        );
      }),
    ),
  );

  validate$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionDeployFormActions.validate),
      switchMap(({ file }) => {
        const blob = new Blob([file], { type: 'application/octet-stream' });
        return this.processDefinitionService.validate('dev', blob).pipe(
          map((response) => ProcessDefinitionDeployFormActions.validateSuccess({ response: response.data! })),
          catchError((error) => of(ProcessDefinitionDeployFormActions.validateFailure({ error }))),
        );
      }),
    ),
  );
}
