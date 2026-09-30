import {
    createFeatureSelector,
    createReducer,
    createSelector,
    on,
} from '@ngrx/store';

import {
    initialTeamListState,
    TeamListState,
} from '../types/team-list.state';

import {
    TeamListActions,
} from './team-list.action';

export const TEAM_LIST_FEATURE_KEY =
    'teamList';

export const teamListReducer =
    createReducer(
        initialTeamListState,

        on(
            TeamListActions.loadList,
            (
                state,
                { filter },
            ): TeamListState => ({
                ...state,
                status: 'loading',
                filter,
                error: null,
            }),
        ),

        on(
            TeamListActions.loadListSuccess,
            (
                state,
                {
                    items,
                    pagination,
                },
            ): TeamListState => ({
                ...state,
                status: 'succeeded',
                items,
                pagination,
                error: null,
            }),
        ),

        on(
            TeamListActions.loadListFailure,
            (
                state,
                { error },
            ): TeamListState => ({
                ...state,
                status: 'failed',
                error,
            }),
        ),

        on(
            TeamListActions.createTeam,
            (
                state,
            ): TeamListState => ({
                ...state,
                createStatus: 'loading',
                createError: null,
                createdTeam: null,
            }),
        ),

        on(
            TeamListActions.createTeamSuccess,
            (
                state,
                { team },
            ): TeamListState => ({
                ...state,
                createStatus: 'succeeded',
                createError: null,
                createdTeam: team,
            }),
        ),

        on(
            TeamListActions.createTeamFailure,
            (
                state,
                { error },
            ): TeamListState => ({
                ...state,
                createStatus: 'failed',
                createError: error,
                createdTeam: null,
            }),
        ),

        on(
            TeamListActions.clearCreateState,
            (
                state,
            ): TeamListState => ({
                ...state,
                createStatus: 'idle',
                createError: null,
                createdTeam: null,
            }),
        ),

        on(
            TeamListActions.changePage,
            (
                state,
                { page },
            ): TeamListState => ({
                ...state,
                filter: {
                    ...state.filter,
                    page,
                },
            }),
        ),

        on(
            TeamListActions.changePageSize,
            (
                state,
                { pageSize },
            ): TeamListState => ({
                ...state,
                filter: {
                    ...state.filter,
                    page: 1,
                    pageSize,
                },
            }),
        ),

        on(
            TeamListActions.changeSearch,
            (
                state,
                { search },
            ): TeamListState => ({
                ...state,
                filter: {
                    ...state.filter,
                    page: 1,
                    search,
                },
            }),
        ),

        on(
            TeamListActions.changeStatus,
            (
                state,
                { status },
            ): TeamListState => ({
                ...state,
                filter: {
                    ...state.filter,
                    page: 1,
                    status,
                },
            }),
        ),

        on(
            TeamListActions.changeSort,
            (
                state,
                {
                    sortBy,
                    sortDir,
                },
            ): TeamListState => ({
                ...state,
                filter: {
                    ...state.filter,
                    page: 1,
                    sortBy,
                    sortDir,
                },
            }),
        ),

        on(
            TeamListActions.refresh,
            (
                state,
            ): TeamListState => ({
                ...state,
                status: 'loading',
                error: null,
            }),
        ),

        on(
            TeamListActions.reset,
            (): TeamListState => ({
                ...initialTeamListState,
                filter: {
                    ...initialTeamListState
                        .filter,
                },
            }),
        ),
    );

export const selectTeamListState =
    createFeatureSelector<TeamListState>(
        TEAM_LIST_FEATURE_KEY,
    );

export const selectTeamListItems =
    createSelector(
        selectTeamListState,
        state => state.items,
    );

export const selectTeamListPagination =
    createSelector(
        selectTeamListState,
        state => state.pagination,
    );

export const selectTeamListFilter =
    createSelector(
        selectTeamListState,
        state => state.filter,
    );

export const selectTeamListStatus =
    createSelector(
        selectTeamListState,
        state => state.status,
    );

export const selectTeamListError =
    createSelector(
        selectTeamListState,
        state => state.error,
    );

export const selectTeamCreateStatus =
    createSelector(
        selectTeamListState,
        state => state.createStatus,
    );

export const selectTeamCreateError =
    createSelector(
        selectTeamListState,
        state => state.createError,
    );

export const selectCreatedTeam =
    createSelector(
        selectTeamListState,
        state => state.createdTeam,
    );