export type TeamLifecycleStatus =
    | 'active'
    | 'deleted'
    | 'all';

export type TeamItemStatus =
    Exclude<TeamLifecycleStatus, 'all'>;

export type TeamSortField =
    | 'name'
    | 'displayName'
    | 'createdAt'
    | 'updatedAt';

export type TeamSortDirection =
    | 'asc'
    | 'desc';

export type TeamPageSize =
    | 20
    | 50
    | 100;

export interface ListTeamsRequest {
    page?: number;
    pageSize?: TeamPageSize;
    search?: string;
    status?: TeamLifecycleStatus;
    sortBy?: TeamSortField;
    sortDir?: TeamSortDirection;
}

export interface TeamListItemResponse {
    id: string;
    name: string;
    displayName: string;
    description: string | null;
    status: TeamItemStatus;
    createdAt: string;
    updatedAt: string;
    deletedAt: string | null;
}

export interface TeamPaginationResponse {
    page: number;
    pageSize: number;
    totalItems: number;
    totalPages: number;
    hasPrevious: boolean;
    hasNext: boolean;
}

export interface TeamSortResponse {
    sortBy: TeamSortField;
    sortDir: TeamSortDirection;
}

export interface TeamFilterResponse {
    search: string | null;
    status: TeamLifecycleStatus;
}

export interface TeamListResponseMeta {
    correlationId: string;
    timestamp: string;
}

export interface TeamListResponse {
    success: true;
    data: TeamListItemResponse[];
    pagination: TeamPaginationResponse;
    sort: TeamSortResponse;
    filter: TeamFilterResponse;
    meta: TeamListResponseMeta;
}