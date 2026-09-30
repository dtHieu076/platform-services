import {
    TeamLifecycleStatus,
    TeamPageSize,
    TeamSortDirection,
    TeamSortField,
} from '../contracts';

export interface TeamListFilter {
    page: number;
    pageSize: TeamPageSize;
    search?: string;
    status: TeamLifecycleStatus;
    sortBy: TeamSortField;
    sortDir: TeamSortDirection;
}