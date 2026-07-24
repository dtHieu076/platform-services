import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { EnvironmentActions } from './environment.action';
import { EnvironmentService } from '../../../../core/api';

@Injectable()
export class EnvironmentEffects {
  constructor(
    private actions$: Actions,
    private environmentService: EnvironmentService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EnvironmentActions.loadList),
      switchMap(() =>
        this.environmentService.environmentList().pipe(
          map((response) => EnvironmentActions.loadListSuccess({ response: response.data || [] })),
          catchError((error) => of(EnvironmentActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  createEnvironment$ = createEffect(() =>
    this.actions$.pipe(
      ofType(EnvironmentActions.createEnvironment),
      switchMap(({ request }) =>
        this.environmentService.environmentCreate(request).pipe(
          map((response) => EnvironmentActions.createEnvironmentSuccess({ response: response.data! })),
          catchError((error) => of(EnvironmentActions.createEnvironmentFailure({ error }))),
        ),
      ),
    ),
  );
}
