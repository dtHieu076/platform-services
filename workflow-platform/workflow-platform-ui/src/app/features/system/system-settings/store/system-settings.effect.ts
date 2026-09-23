import { normalizeApiError } from '../../../../core/http/http-error.util';
import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { SystemConfigService } from '../services/system-config.service';
import { SystemSettingsActions } from './system-settings.action';

@Injectable()
export class SystemSettingsEffects {
  constructor(
    private readonly actions$: Actions,
    private readonly systemConfigService: SystemConfigService,
  ) {}

  updateConfig$ = createEffect(() => this.actions$.pipe(
    ofType(SystemSettingsActions.updateConfig),
    switchMap(({ request }) => this.systemConfigService.update(request).pipe(
      map(response => SystemSettingsActions.updateConfigSuccess({ response: response.data! })),
      catchError(error => of(SystemSettingsActions.updateConfigFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
