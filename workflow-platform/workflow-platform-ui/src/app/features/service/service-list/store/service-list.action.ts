import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ServiceResponse,
  PageResponseServiceResponse,
} from '../../../../core/api';

export interface ServiceListFilter {
  page?: number;
  pageSize?: number;
  status?: string;
  ownerTeamId?: string;
}

export const ServiceListActions = createActionGroup({
  source: 'ServiceList',
  events: {
    'Load List': props<{ filter: ServiceListFilter }>(),
    'Load List Success': props<{ response: PageResponseServiceResponse }>(),
    'Load List Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
