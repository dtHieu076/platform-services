import { Injectable } from "@angular/core";
import { Actions, createEffect, ofType } from "@ngrx/effects";
import { of } from "rxjs";
import { catchError, map, switchMap } from "rxjs/operators";
import { TaskListActions } from "./task-list.action";
import { JobService } from "../../../../core/api";

@Injectable()
export class TaskListEffects {
  constructor(
    private actions$: Actions,
    private jobService: JobService,
  ) { }

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TaskListActions.loadList),
      switchMap(({ filter }) =>
        this.jobService.list9(
          "dev",
          filter.page || 1,
          filter.pageSize || 20,
          filter.status || ["pending", "locked"],
          filter.topicId,
          undefined,
          undefined,
          filter.processDefinitionId,
          filter.processInstanceId,
          undefined,
          undefined,
          undefined,
          undefined,
          undefined,
          undefined
        ).pipe(
          map((response) => TaskListActions.loadListSuccess({ response })),
          catchError((error) => of(TaskListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );
}
