import { Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { TeamListActions } from './team-list.action';
import { TeamService } from '../../../../core/api';

@Injectable()
export class TeamListEffects {
  constructor(
    private actions$: Actions,
    private teamService: TeamService,
  ) {}

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TeamListActions.loadList),
      switchMap(({ filter }) =>
        this.teamService.list3(
          filter.page || 1,
          filter.pageSize || 20,
          filter.search
        ).pipe(
          map((response) => TeamListActions.loadListSuccess({ response })),
          catchError((error) => of(TeamListActions.loadListFailure({ error }))),
        ),
      ),
    ),
  );

  createTeam$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TeamListActions.createTeam),
      switchMap(({ request }) =>
        this.teamService.create2(request).pipe(
          map((response) => TeamListActions.createTeamSuccess({ response: response.data! })),
          catchError((error) => of(TeamListActions.createTeamFailure({ error }))),
        ),
      ),
    ),
  );

  updateTeam$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TeamListActions.updateTeam),
      switchMap(({ id, request }) =>
        this.teamService.update1(request).pipe(
          map((response) => TeamListActions.updateTeamSuccess({ response: response.data! })),
          catchError((error) => of(TeamListActions.updateTeamFailure({ error }))),
        ),
      ),
    ),
  );

  deleteTeam$ = createEffect(() =>
    this.actions$.pipe(
      ofType(TeamListActions.deleteTeam),
      switchMap(({ id }) =>
        this.teamService.delete2().pipe(
          map(() => TeamListActions.deleteTeamSuccess({ id })),
          catchError((error) => of(TeamListActions.deleteTeamFailure({ error }))),
        ),
      ),
    ),
  );
}
