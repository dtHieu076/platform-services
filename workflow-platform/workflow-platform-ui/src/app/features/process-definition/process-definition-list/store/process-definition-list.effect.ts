import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import {
    catchError,
    map,
    switchMap,
    withLatestFrom,
} from 'rxjs/operators';

import { EnvContextService } from '../../../../core/context/env-context.service';
import { normalizeApiError } from '../../../../core/http/http-error.util';
import { ProcessDefinitionService } from '../../services/process-definition.service';
import { ProcessDefinitionListState } from '../types/process-definition-list.state';
import { ProcessDefinitionListActions } from './process-definition-list.action';
import { selectProcessDefinitionListState } from './process-definition-list.reducer';

@Injectable()
export class ProcessDefinitionListEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(ProcessDefinitionService);
  private readonly store = inject(Store);
  private readonly env = inject(EnvContextService);

    readonly loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionListActions.loadList),
      switchMap(({ filter }) =>
          this.api
              .processDefinitionList(
                  this.env.current(),
              filter
          )
              .pipe(
                  map((response) =>
                      ProcessDefinitionListActions.loadListSuccess({
                          items: response.data ?? [],
                          pagination: response.pagination ?? null,
                      })
                  ),
              catchError((error) =>
                  of(
                      ProcessDefinitionListActions.loadListFailure({
                          error: normalizeApiError(error),
                      })
                  )
              )
          )
      )
    )
  );

    readonly refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(ProcessDefinitionListActions.refresh),
        withLatestFrom(
            this.store.select(selectProcessDefinitionListState)
        ),
        map(([, state]: [unknown, ProcessDefinitionListState]) =>
            ProcessDefinitionListActions.loadList({
                filter: state.filter,
            })
        )
    )
  );
}