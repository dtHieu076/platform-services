import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { JobResponse } from '../../models';
import {Pagination} from '../../../../share/contracts/http';
import { TaskListFilter, TaskListView, JobDetailResponse } from '../store/task-list.action';

export interface TaskListState {
  status: OperationStatus;
  items: JobResponse[];
  pagination: Pagination | null;
  filter: TaskListFilter;
  view: TaskListView;
  error: ApplicationError | null;

  detailStatus: OperationStatus;
  detail: JobDetailResponse | null;
  detailError: ApplicationError | null;
}

export const initialTaskListState: TaskListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: {
    page: 1,
    pageSize: 20,
    status: ['pending', 'locked'],
    sortBy: 'createdAt',
    sortDir: 'desc',
  },
  view: 'active',
  error: null,
  detailStatus: 'idle',
  detail: null,
  detailError: null,
};
