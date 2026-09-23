import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store'; import { RegisterServiceRequest, ServiceResponse } from '../../models/index';

export interface ServiceListFilter {
  page?: number;
  pageSize?: number;
  status?: string;
  ownerTeamId?: string;
  search?: string;
  connectionStatus?: string;
}

export const ServiceListActions = createActionGroup({
  source: 'ServiceList',
  events: {
    // Load list (US-029)
    'Load List': props<{ filter: ServiceListFilter }>(),
    'Load List Success': props<{ items: Array<ServiceResponse>; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    // Local filter management
    'Set Filter': props<{ filter: Partial<ServiceListFilter> }>(),
    'Clear Filter': emptyProps(),

    // Register (US-026)
    'Register Service': props<{ request: RegisterServiceRequest }>(),
    'Register Service Success': props<{ response: ServiceResponse }>(),
    'Register Service Failure': props<{ error: ApplicationError }>(),

    // Unregister — vẫn giữ nhưng logic phải qua modal (US-051)
    'Delete Service': props<{ id: string; reason: string; confirmId: string }>(),
    'Delete Service Success': props<{ id: string }>(),
    'Delete Service Failure': props<{ error: ApplicationError }>(),

    // NEW – Bulk suspend (Part 2.3)
    'Bulk Suspend': props<{ serviceIds: string[]; reason: string }>(),
    'Bulk Suspend Success': props<{ affectedIds: string[] }>(),
    'Bulk Suspend Failure': props<{ error: ApplicationError }>(),

    // Reset state
    'Reset': emptyProps(),
  },
});
