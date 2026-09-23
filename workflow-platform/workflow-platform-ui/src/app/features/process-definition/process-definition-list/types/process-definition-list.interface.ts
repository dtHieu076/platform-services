import { ProcessDefinitionStatus } from '../../models';

export type ProcessDefinitionSortField =
    | 'name'
    | 'status'
    | 'latestVersion'
    | 'createdAt'
    | 'updatedAt';

export type ProcessDefinitionSortDirection =
    | 'asc'
    | 'desc';

export interface ProcessDefinitionListQuery {
    page: number;
    pageSize: number;
    search?: string;
    status?: ProcessDefinitionStatus;
    ownerTeamId?: string;
    tags?: string[];
    sortBy: ProcessDefinitionSortField;
    sortDir: ProcessDefinitionSortDirection;
}