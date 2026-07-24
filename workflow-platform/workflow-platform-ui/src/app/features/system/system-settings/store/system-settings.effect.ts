import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { SystemSettingsActions } from "./system-settings.action";
import { SystemConfigService } from "../../../../core/api";

@Injectable()
export class SystemSettingsEffects {
  constructor(
    private actions$: Actions,
    private systemConfigService: SystemConfigService,
  ) { }

  updateConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(SystemSettingsActions.updateConfig),
      switchMap(({ request }) =>
        this.systemConfigService.systemConfigUpdate("dev", request).pipe(
          map((response) => SystemSettingsActions.updateConfigSuccess({ response: response.data! })),
          catchError((error) => of(SystemSettingsActions.updateConfigFailure({ error }))),
        ),
      ),
    ),
  );
}
