import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ServiceListActions } from './service-list.action';
import { IntegrationService } from '../../../../core/api';

@Injectable()
export class ServiceListEffects {
  constructor(
    private actions$: Actions,
    private integrationService: IntegrationService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ServiceListActions.loadList),
      switchMap(({ filter }) =>
        this.integrationService.list5(
          'dev',
          filter.page || 1,
          filter.pageSize || 20,
          filter.status,
          filter.ownerTeamId
        ).pipe(
          map((response) => ServiceListActions.loadListSuccess({ response })),
          catchError((error) => of(ServiceListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
