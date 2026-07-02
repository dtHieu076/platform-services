import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessInstanceListActions } from './process-instance-list.action';
import { ProcessInstanceService } from '../../../../core/api';

@Injectable()
export class ProcessInstanceListEffects {
  constructor(
    private actions$: Actions,
    private processInstanceService: ProcessInstanceService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessInstanceListActions.loadList),
      switchMap(({ filter }) =>
        this.processInstanceService.list6(
          'dev',
          filter.page || 1,
          filter.pageSize || 20,
          filter.status || [],
          filter.processDefinitionId,
          filter.processKey,
          filter.businessKey,
          filter.startedByServiceId,
          filter.startedAfter,
          filter.startedBefore,
          filter.hasIncident || false,
          filter.sortBy || 'start_time',
          filter.sortDir || 'desc'
        ).pipe(
          map((response) => ProcessInstanceListActions.loadListSuccess({ response })),
          catchError((error) => of(ProcessInstanceListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
