import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { ProcessDefinitionListActions } from './process-definition-list.action';
import { ProcessDefinitionService } from '../../../../core/api';
import { ProcessDefinitionListState } from '../types/process-definition-list.state';
import { EnvContextService } from '../../../../core/context/env-context.service';

@Injectable()
export class ProcessDefinitionListEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessDefinitionService);
  private readonly store = inject(Store);
  private readonly env = inject(EnvContextService);

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionListActions.loadList),
      switchMap(({ filter }) =>
        this.api.processDefinitionList(
          this.env.current(),
          filter.page ?? 1,
          filter.pageSize ?? 20,
          filter.status,
          filter.teamId,
          filter.search,
          filter.tags,
          filter.sortBy ?? 'createdAt',
          filter.sortDir ?? 'desc',
          'body',
          false,
          { httpHeaderAccept: 'application/json' as any }
        ).pipe(
          map((response) => ProcessDefinitionListActions.loadListSuccess({ response })),
          catchError((error) => of(ProcessDefinitionListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionListActions.refresh),
      withLatestFrom(this.store.select((s: any) => s.processDefinitionList as ProcessDefinitionListState)),
      map(([_, state]) => ProcessDefinitionListActions.loadList({ filter: state.filter })),
    ),
  );
}