import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { Injectable } from '@angular/core'; import { Actions, createEffect, ofType } from '@ngrx/effects'; import { of } from 'rxjs'; import { catchError, map, switchMap } from 'rxjs/operators'; import { BackgroundJobActions } from './background-job.action'; import { BackgroundJobService } from '../../services/background-job.service';

@Injectable()
export class BackgroundJobEffects {
  constructor(
    private actions$: Actions,
    private backgroundJobService: BackgroundJobService,
  ) { }

  // Sửa đổi dòng 18 - 20
  loadJob$ = createEffect(() =>
    this.actions$.pipe(
      ofType(BackgroundJobActions.loadJob),
      switchMap(({ id }) =>
        this.backgroundJobService.getById(id).pipe(
          map((response) => BackgroundJobActions.loadJobSuccess({ response: response.data! })),
          catchError((error) => of(BackgroundJobActions.loadJobFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );
}
