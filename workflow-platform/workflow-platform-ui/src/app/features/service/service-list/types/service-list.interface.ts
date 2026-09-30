import {
    ServiceConnectionStatus,
    ServiceLifecycleStatus,
} from '../../models';

export interface ServiceListQuery {
    page: number;
    pageSize: number;
    search?: string;
    status?: ServiceLifecycleStatus;
    ownerTeamId?: string;
    connectionStatus?: ServiceConnectionStatus;
}