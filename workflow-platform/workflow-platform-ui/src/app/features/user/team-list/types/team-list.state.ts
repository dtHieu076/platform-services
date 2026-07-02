import { TeamResponse, Pagination } from '../../../../core/api';

export interface TeamListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: TeamResponse[];
  pagination: Pagination | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialTeamListState: TeamListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
