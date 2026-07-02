import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { IncidentListActions } from './incident-list.action';
import { IncidentService } from '../../../../core/api';

@Injectable()
export class IncidentListEffects {
  constructor(
    private actions$: Actions,
    private incidentService: IncidentService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(IncidentListActions.loadList),
      switchMap(({ filter }) =>
        this.incidentService.list10(
          'dev',
          filter.page || 1,
          filter.pageSize || 20,
          filter.status || 'open',
          filter.processDefinitionId,
          filter.topicId,
          filter.incidentType,
          filter.createdAfter,
          filter.createdBefore,
          filter.sortBy || 'created_at',
          filter.sortDir || 'desc'
        ).pipe(
          map((response) => IncidentListActions.loadListSuccess({ response })),
          catchError((error) => of(IncidentListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
