import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store, Action } from '@ngrx/store';
import { of, Observable } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { TaskListActions } from './task-list.action';
import { JobService } from '../../../../core/api';
import { TaskListState } from '../types/task-list.state';
import { TopicListActions } from '../../../topic/topic-list/store/topic-list.action';

@Injectable()
export class TaskListEffects {
  private readonly actions$ = inject(Actions);
  private readonly api = inject(JobService);
  private readonly store = inject(Store);

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TaskListActions.loadList),
      switchMap(({ filter }) =>
        this.api.jobList(
          'dev',
          filter.page ?? 1,
          filter.pageSize ?? 20,
          filter.status,
          filter.topicId,
          filter.topicName,
          filter.processDefinitionId,
          filter.processInstanceId,
          filter.lockedByServiceId,
          filter.createdAfter,
          filter.createdBefore,
          filter.sortBy ?? 'createdAt',
          filter.sortDir ?? 'desc',
        ).pipe(
          map((response) => TaskListActions.loadListSuccess({ response })),
          catchError((error) => of(TaskListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  refresh$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TaskListActions.refresh),
      withLatestFrom(this.store.select((s: any) => s.taskList as TaskListState)),
      switchMap(([_, state]) =>
        this.api.jobList(
          'dev',
          state.filter.page ?? 1,
          state.filter.pageSize ?? 20,
          state.filter.status,
          state.filter.topicId,
          state.filter.topicName,
          state.filter.processDefinitionId,
          state.filter.processInstanceId,
          state.filter.lockedByServiceId,
          state.filter.createdAfter,
          state.filter.createdBefore,
          state.filter.sortBy ?? 'createdAt',
          state.filter.sortDir ?? 'desc',
        ).pipe(
          map((response) => TaskListActions.loadListSuccess({ response })),
          catchError((error) => of(TopicListActions.loadListFailure({ error }))), // Fix typo từ file gốc
        ),
      ),
    ),
  );

  loadJobDetail$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TaskListActions.loadJobDetail),
      switchMap(({ id }) =>
        ((this.api as any).getById(id) as Observable<any>).pipe(
          map((r: any) => TaskListActions.loadJobDetailSuccess({ response: r.data! })),
          catchError((error) => of(TaskListActions.loadJobDetailFailure({ error })))
        ) as Observable<Action>
      )
    )
  );
}