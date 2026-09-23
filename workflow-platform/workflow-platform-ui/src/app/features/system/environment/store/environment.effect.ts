import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { EnvironmentService } from '../services/environment.service';
import { EnvironmentActions } from './environment.action';

@Injectable()
export class EnvironmentEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly environmentService: EnvironmentService,
  ) {}

  loadList$ = createEffect(() => this.actions$.pipe(
    ofType(EnvironmentActions.loadList),
    switchMap(() => this.environmentService.list().pipe(
      map(response => EnvironmentActions.loadListSuccess({ response: response.data || [] })),
      catchError(error => of(EnvironmentActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));

  createEnvironment$ = createEffect(() => this.actions$.pipe(
    ofType(EnvironmentActions.createEnvironment),
    switchMap(({ request }) => this.environmentService.create(request).pipe(
      map(response => EnvironmentActions.createEnvironmentSuccess({ response: response.data! })),
      catchError(error => of(EnvironmentActions.createEnvironmentFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
