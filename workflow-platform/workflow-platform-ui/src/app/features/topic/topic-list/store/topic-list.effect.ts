import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, mergeMap, switchMap, withLatestFrom } from 'rxjs/operators';
import { TopicListActions } from './topic-list.action';
import { TopicService } from '../../../../core/api';
import { TopicListState } from '../types/topic-list.state';

@Injectable()
export class TopicListEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(TopicService);
  private readonly store = inject(Store);

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.loadList),
      switchMap(({ filter }) =>
        this.api.topicList(
          'dev',
          filter.page ?? 1,
          filter.pageSize ?? 20,
          filter.search,
          filter.ownerTeamId,
        ).pipe(
          map((response) => TopicListActions.loadListSuccess({ response })),
          catchError((error) => of(TopicListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.refresh),
      withLatestFrom(this.store.select((s: any) => s.topicList as TopicListState)),
      switchMap(([_, state]) =>
        this.api.topicList(
          'dev',
          state.filter.page ?? 1,
          state.filter.pageSize ?? 20,
          state.filter.search,
          state.filter.ownerTeamId,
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
      mergeMap(({ id, config }) =>
        this.api.topicUpdateConfig('dev', id, config).pipe(
          map((r) => TopicListActions.updateConfigSuccess({ id, response: r.data! })),
          catchError((error) => of(TopicListActions.updateConfigFailure({ id, error }))),
        ),
      ),
    ),
  );

  // TODO backend: GET /api/v1/topics/{id}
  loadTopicDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.loadTopicDetail),
      switchMap(() =>
        of(
          TopicListActions.loadTopicDetailFailure({
            error: new Error('API GET /topics/{id} chưa được backend triển khai'),
          }),
        ),
      ),
    ),
  );

  // TODO backend: GET /api/v1/topics/{id}/config-history
  loadConfigHistory$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TopicListActions.loadConfigHistory),
      switchMap(() =>
        of(
          TopicListActions.loadConfigHistoryFailure({
            error: new Error('API GET /topics/{id}/config-history chưa được backend triển khai'),
          }),
        ),
      ),
    ),
  );
}