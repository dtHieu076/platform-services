import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { ProcessDefinitionListActions } from './process-definition-list.action';
import { ProcessDefinitionService } from '../../../../core/api';

@Injectable()
export class ProcessDefinitionListEffects {
  constructor(
    private actions$: Actions,
    private processDefinitionService: ProcessDefinitionService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionListActions.loadList),
      switchMap(({ filter }) =>
        this.processDefinitionService.list7(
          'dev',
          filter.page || 1,
          filter.pageSize || 20,
          filter.status,
          filter.teamId,
          filter.search,
          filter.tags || [],
          filter.sortBy || 'created_at',
          filter.sortDir || 'desc'
        ).pipe(
          map((response) => ProcessDefinitionListActions.loadListSuccess({ response })),
          catchError((error) => of(ProcessDefinitionListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
