import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  UserResponse,
  PageResponseUserResponse,
} from '../../../../core/api';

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
    'Load List Success': props<{ response: PageResponseUserResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Create User': props<{ request: any }>(),
    'Create User Success': props<{ response: UserResponse }>(),
    'Create User Failure': props<{ error: any }>(),
    'Update User': props<{ id: string; request: any }>(),
    'Update User Success': props<{ response: UserResponse }>(),
    'Update User Failure': props<{ error: any }>(),
    'Delete User': props<{ id: string }>(),
    'Delete User Success': props<{ id: string }>(),
    'Delete User Failure': props<{ error: any }>(),
    'Update Roles': props<{ id: string; roles: string[] }>(),
    'Update Roles Success': props<{ response: UserResponse }>(),
    'Update Roles Failure': props<{ error: any }>(),
    'Update Team Scopes': props<{ id: string; teamIds: string[] }>(),
    'Update Team Scopes Success': props<{ response: UserResponse }>(),
    'Update Team Scopes Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
