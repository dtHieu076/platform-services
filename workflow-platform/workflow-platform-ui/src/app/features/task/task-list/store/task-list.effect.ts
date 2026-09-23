import { normalizeApiError } from '../../../../core/http/http-error.util';
import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { of } from 'rxjs';
import { catchError, map, switchMap, withLatestFrom } from 'rxjs/operators';
import { JobService } from '../../services/job.service';
import { TaskListActions } from './task-list.action';
import { TaskListState } from '../types/task-list.state';

@Injectable()
export class TaskListEffects {
  private readonly actions$ = inject(Actions);
  private readonly jobs = inject(JobService);
  private readonly store = inject(Store);

  loadList$ = createEffect(() => this.actions$.pipe(
    ofType(TaskListActions.loadList),
    switchMap(({ filter }) => this.jobs.list(filter).pipe(
      map(response => TaskListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
      catchError(error => of(TaskListActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));

  refresh$ = createEffect(() => this.actions$.pipe(
    ofType(TaskListActions.refresh),
    withLatestFrom(this.store.select((s: any) => s.taskList as TaskListState)),
    switchMap(([_, state]) => this.jobs.list(state.filter).pipe(
      map(response => TaskListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
      catchError(error => of(TaskListActions.loadListFailure({ error:normalizeApiError(error)}))),
    )),
  ));

  loadJobDetail$ = createEffect(() => this.actions$.pipe(
    ofType(TaskListActions.loadJobDetail),
    switchMap(({ id }) => this.jobs.getById(id).pipe(
      map(response => TaskListActions.loadJobDetailSuccess({ response: response.data! })),
      catchError(error => of(TaskListActions.loadJobDetailFailure({ error:normalizeApiError(error)}))),
    )),
  ));
}
