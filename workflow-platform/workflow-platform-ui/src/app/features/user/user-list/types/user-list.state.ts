import { UserResponse, Pagination } from '../../../../core/api';

export interface UserListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: UserResponse[];
  pagination: Pagination | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialUserListState: UserListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
