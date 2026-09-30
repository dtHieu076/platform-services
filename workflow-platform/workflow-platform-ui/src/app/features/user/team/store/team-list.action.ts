import {
    createActionGroup,
    emptyProps,
    props,
} from '@ngrx/store';

import {
    ApplicationError,
} from '../../../../core/http/http-error.util';

import {
    CreateTeamRequest,
    TeamDetailResponse,
    TeamLifecycleStatus,
    TeamListItemResponse,
    TeamPageSize,
    TeamPaginationResponse,
    TeamSortDirection,
    TeamSortField,
} from '../contracts';

import {
    TeamListFilter,
} from '../types/team-list.interface';

export const TeamListActions =
    createActionGroup({
        source: 'Team List',
        events: {
            'Load List': props<{
                filter: TeamListFilter;
            }>(),

            'Load List Success': props<{
                items: TeamListItemResponse[];
                pagination:
                TeamPaginationResponse;
            }>(),

            'Load List Failure': props<{
                error: ApplicationError;
            }>(),

            'Create Team': props<{
                request: CreateTeamRequest;
            }>(),

            'Create Team Success': props<{
                team: TeamDetailResponse;
            }>(),

            'Create Team Failure': props<{
                error: ApplicationError;
            }>(),

            'Clear Create State':
                emptyProps(),

            'Change Page': props<{
                page: number;
            }>(),

            'Change Page Size': props<{
                pageSize: TeamPageSize;
            }>(),

            'Change Search': props<{
                search?: string;
            }>(),

            'Change Status': props<{
                status: TeamLifecycleStatus;
            }>(),

            'Change Sort': props<{
                sortBy: TeamSortField;
                sortDir: TeamSortDirection;
            }>(),

            Refresh: emptyProps(),
            Reset: emptyProps(),
        },
    });