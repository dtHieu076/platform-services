import { TopicResponse, Pagination } from '../../../../core/api';
import {
  TopicListFilter,
  TopicDetailResponse,
  TopicConfigHistoryEntry,
} from '../store/topic-list.action';

export interface TopicListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: TopicResponse[];
  pagination: Pagination | null;
  filter: TopicListFilter;
  error: any | null;

  // Row-level action tracking cho updateConfig
  rowActionStatus: Record<string, 'idle' | 'loading' | 'succeeded' | 'failed'>;
  rowActionError: Record<string, any>;

  // Detail
  detailStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  detail: TopicDetailResponse | null;
  detailError: any | null;

  // Config history
  configHistoryStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  configHistory: Record<string, TopicConfigHistoryEntry[]>;
  configHistoryError: any | null;
}

export const initialTopicListState: TopicListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: { page: 1, pageSize: 20 },
  error: null,
  rowActionStatus: {},
  rowActionError: {},
  detailStatus: 'idle',
  detail: null,
  detailError: null,
  configHistoryStatus: 'idle',
  configHistory: {},
  configHistoryError: null,
};