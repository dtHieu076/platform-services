import { normalizeApiError } from '../../../../core/http/http-error.util';
﻿import { Injectable } from '@angular/core'; import { Actions, createEffect, ofType } from '@ngrx/effects'; import { of } from 'rxjs'; import { catchError, map, switchMap } from 'rxjs/operators'; import { UserListActions } from './user-list.action'; import { UserService } from '../../services/user.service';

@Injectable()
export class UserListEffects {
  constructor(
    private actions$: Actions,
    private userService: UserService,
  ) { }

  loadList$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.loadList),
      switchMap(({ filter }) =>
        this.userService.userList(
          filter.page || 1,
          filter.pageSize || 20,
          filter.search,
          filter.teamId
        ).pipe(
          map((response) => UserListActions.loadListSuccess({
                items: response.data ?? [],
                pagination: response.pagination ?? null,
              })),
          catchError((error) => of(UserListActions.loadListFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  createUser$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.createUser),
      switchMap(({ request }) =>
        this.userService.userCreate(request).pipe(
          map((response) => UserListActions.createUserSuccess({ response: response.data! })),
          catchError((error) => of(UserListActions.createUserFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  // Sửa đổi dòng 46 - 87
  updateUser$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.updateUser),
      switchMap(({ id, request }) =>
        this.userService.userUpdate(id, request).pipe(
          map((response) => UserListActions.updateUserSuccess({ response: response.data! })),
          catchError((error) => of(UserListActions.updateUserFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  deleteUser$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.deleteUser),
      switchMap(({ id }) =>
        this.userService.userDelete(id).pipe(
          map(() => UserListActions.deleteUserSuccess({ id })),
          catchError((error) => of(UserListActions.deleteUserFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  updateRoles$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.updateRoles),
      switchMap(({ id, roles }) =>
        this.userService.userUpdateRoles(id, { roles }).pipe(
          map((response) => UserListActions.updateRolesSuccess({ response: response.data! })),
          catchError((error) => of(UserListActions.updateRolesFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );

  updateTeamScopes$ = createEffect(() =>
    this.actions$.pipe(
      ofType(UserListActions.updateTeamScopes),
      switchMap(({ id, teamIds }) =>
        this.userService.userUpdateTeamScopes(id, { teamIds }).pipe(
          map((response) => UserListActions.updateTeamScopesSuccess({ response: response.data! })),
          catchError((error) => of(UserListActions.updateTeamScopesFailure({ error:normalizeApiError(error)}))),
        ),
      ),
    ),
  );
}
