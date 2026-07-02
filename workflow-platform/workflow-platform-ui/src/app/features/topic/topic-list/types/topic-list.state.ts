import { TopicResponse, Pagination } from '../../../../core/api';

export interface TopicListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: TopicResponse[];
  pagination: Pagination | null;
  error: any | null;
  actionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  actionError: any | null;
}

export const initialTopicListState: TopicListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
