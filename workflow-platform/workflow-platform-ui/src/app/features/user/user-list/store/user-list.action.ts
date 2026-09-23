import { CreateUserRequest, UpdateUserRequest } from '../../models';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store'; import { UserResponse } from '../../models/index';

export interface UserListFilter {
  page?: number;
  pageSize?: number;
  search?: string;
  teamId?: string;
}

export const UserListActions = createActionGroup({
  source: 'UserList',
  events: {
    'Load List': props<{ filter: UserListFilter }>(),
    'Load List Success': props<{ items: Array<UserResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),
    'Create User': props<{ request: CreateUserRequest }>(),
    'Create User Success': props<{ response: UserResponse }>(),
    'Create User Failure': props<{ error: ApplicationError }>(),
    'Update User': props<{ id: string; request: UpdateUserRequest }>(),
    'Update User Success': props<{ response: UserResponse }>(),
    'Update User Failure': props<{ error: ApplicationError }>(),
    'Delete User': props<{ id: string }>(),
    'Delete User Success': props<{ id: string }>(),
    'Delete User Failure': props<{ error: ApplicationError }>(),
    'Update Roles': props<{ id: string; roles: string[] }>(),
    'Update Roles Success': props<{ response: UserResponse }>(),
    'Update Roles Failure': props<{ error: ApplicationError }>(),
    'Update Team Scopes': props<{ id: string; teamIds: string[] }>(),
    'Update Team Scopes Success': props<{ response: UserResponse }>(),
    'Update Team Scopes Failure': props<{ error: ApplicationError }>(),
    'Reset': emptyProps(),
  },
});
