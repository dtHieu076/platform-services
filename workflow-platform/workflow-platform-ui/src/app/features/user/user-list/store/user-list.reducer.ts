import { createReducer, on } from '@ngrx/store';
import { UserListState, initialUserListState } from '../types/user-list.state';
import { UserListActions } from './user-list.action';

export const userListReducer = createReducer(
  initialUserListState,
  on(UserListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(UserListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(UserListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(UserListActions.createUser, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(UserListActions.createUserSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: [response, ...state.items],
  })),
  on(UserListActions.createUserFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(UserListActions.updateUserSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(UserListActions.deleteUserSuccess, (state, { id }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.filter((item) => item.id !== id),
  })),
  on(UserListActions.updateRolesSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(UserListActions.updateTeamScopesSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(UserListActions.reset, () => ({
    ...initialUserListState,
  })),
);
