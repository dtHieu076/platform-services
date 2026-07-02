import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { TopicListActions } from './topic-list.action';
import { TopicService } from '../../../../core/api';

@Injectable()
export class TopicListEffects {
  constructor(
    private actions$: Actions,
    private topicService: TopicService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.loadList),
      switchMap(({ filter }) =>
        this.topicService.list2(
          'dev',
          filter.page || 1,
          filter.pageSize || 20,
          filter.search,
          filter.ownerTeamId
        ).pipe(
          map((response) => TopicListActions.loadListSuccess({ response })),
          catchError((error) => of(TopicListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  updateConfig$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.updateConfig),
      switchMap(({ id, config }) =>
        this.topicService.updateConfig('dev', config).pipe(
          map((response) => TopicListActions.updateConfigSuccess({ response: response.data! })),
          catchError((error) => of(TopicListActions.updateConfigFailure({ error }))),
        ),
      ),
    ),
  );
}
