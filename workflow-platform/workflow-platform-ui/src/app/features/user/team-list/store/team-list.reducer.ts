import { createReducer, on } from '@ngrx/store';
import { TeamListState, initialTeamListState } from '../types/team-list.state';
import { TeamListActions } from './team-list.action';

export const teamListReducer = createReducer(
  initialTeamListState,
  on(TeamListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(TeamListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(TeamListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(TeamListActions.createTeamSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: [response, ...state.items],
  })),
  on(TeamListActions.updateTeamSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(TeamListActions.deleteTeamSuccess, (state, { id }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.filter((item) => item.id !== id),
  })),
  on(TeamListActions.reset, () => ({
    ...initialTeamListState,
  })),
);
