import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { Injectable } from '@angular/core';
 import { Actions, createEffect, ofType } from '@ngrx/effects';
 import { of } from 'rxjs';
 import { catchError, map, switchMap } from 'rxjs/operators';
 import { AuthSettingsActions } from './auth-settings.action';
import { AuthService } from '../../../audit/auth/services/auth.service';

@Injectable()
export class AuthSettingsEffects {
  constructor(
    private actions$: Actions,
    private authService: AuthService,
  ) { }

  configureSso$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthSettingsActions.configureSSO),
      switchMap(({ request }) =>
        this.authService.authConfigureSso(request).pipe(
          map((response) => AuthSettingsActions.configureSSOSuccess({ response: response.data! })),
          catchError((error) => of(AuthSettingsActions.configureSSOFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  testConnection$ = createEffect(() =>
    this.actions$.pipe(
      ofType(AuthSettingsActions.testConnection),
      switchMap(({ request }) =>
        this.authService.authTestSsoConnection(request).pipe(
          map((response) => AuthSettingsActions.testConnectionSuccess({ response: response.data! })),
          catchError((error) => of(AuthSettingsActions.testConnectionFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );
}
