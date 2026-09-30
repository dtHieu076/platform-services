import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { RegisterServiceRequest, ServiceListItemResponse, ServiceResponse } from '../../models';
import { ServiceListQuery } from '../types/service-list.interface';

export const ServiceListActions = createActionGroup({
    source: 'ServiceList',
    events: {
        'Load List': props<{ filter: ServiceListQuery }>(),
        'Load List Success': props<{ items: ServiceListItemResponse[]; pagination: Pagination | null }>(),
        'Load List Failure': props<{ error: ApplicationError }>(),

        'Set Filter': props<{ filter: Partial<ServiceListQuery> }>(),
        'Clear Filter': emptyProps(),

        'Register Service': props<{ request: RegisterServiceRequest }>(),
        'Register Service Success': props<{ response: ServiceResponse }>(),
        'Register Service Failure': props<{ error: ApplicationError }>(),

        'Delete Service': props<{ id: string; reason: string; confirmId: string }>(),
        'Delete Service Success': props<{ id: string }>(),
        'Delete Service Failure': props<{ error: ApplicationError }>(),

        'Bulk Suspend': props<{ serviceIds: string[]; reason: string }>(),
        'Bulk Suspend Success': props<{ affectedIds: string[] }>(),
        'Bulk Suspend Failure': props<{ error: ApplicationError }>(),

        Reset: emptyProps(),
    },
});