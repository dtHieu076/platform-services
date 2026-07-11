import { Pagination, JobResponse } from '../../../../core/api';
import { TaskListFilter, TaskListView, JobDetailResponse } from '../store/task-list.action';

export interface TaskListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: JobResponse[];
  pagination: Pagination | null;
  filter: TaskListFilter;
  view: TaskListView;
  error: any | null;

  detailStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: JobDetailResponse | null;
  detailError: any | null;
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