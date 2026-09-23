import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { ServiceResponse } from '../../models/index';
import {Pagination} from '../../../../share/contracts/http';
import { ServiceListFilter } from '../store/service-list.action';

export interface ServiceListState {
  status: OperationStatus;
  items: ServiceResponse[];
  pagination: Pagination | null;
  filter: ServiceListFilter;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

export const initialServiceListState: ServiceListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: { page: 1, pageSize: 20 },
  error: null,
  actionStatus: 'idle',
  actionError: null
};
