import {
    ApplicationError,
} from '../../../../core/http/http-error.util';

import {
    OperationStatus,
} from '../../../../share/state/operation-status';

import {
    TeamDetailResponse,
    TeamListItemResponse,
    TeamPaginationResponse,
} from '../contracts';

import {
    TeamListFilter,
} from './team-list.interface';

export interface TeamListState {
    status: OperationStatus;
    items: TeamListItemResponse[];
    pagination:
        TeamPaginationResponse | null;
    filter: TeamListFilter;
    error: ApplicationError | null;

    createStatus: OperationStatus;
    createError: ApplicationError | null;
    createdTeam:
        TeamDetailResponse | null;
}

export const initialTeamListState:
    TeamListState = {
        status: 'idle',
        items: [],
        pagination: null,
        filter: {
            page: 1,
            pageSize: 20,
            status: 'active',
            sortBy: 'createdAt',
            sortDir: 'desc',
        },
        error: null,

        createStatus: 'idle',
        createError: null,
        createdTeam: null,
    };