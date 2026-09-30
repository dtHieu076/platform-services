import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { OperationStatus } from '../../../../share/state/operation-status';
import { ServiceListItemResponse, ServiceResponse } from '../../models';
import { ServiceListQuery } from './service-list.interface';

export interface ServiceListState {
    status: OperationStatus;
    items: ServiceListItemResponse[];
    pagination: Pagination | null;
    filter: ServiceListQuery;
    error: ApplicationError | null;

    actionStatus: OperationStatus;
    actionError: ApplicationError | null;

    registeredService: ServiceResponse | null;
}

export const initialServiceListState: ServiceListState = {
    status: 'idle',
    items: [],
    pagination: null,
    filter: {
        page: 1,
        pageSize: 20,
    },
    error: null,

    actionStatus: 'idle',
    actionError: null,

    registeredService: null,
};