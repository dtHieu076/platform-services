import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { TopicResponse } from '../../models';
import {Pagination} from '../../../../share/contracts/http';
import {
  TopicListFilter,
  TopicDetailResponse,
  TopicConfigHistoryEntry,
} from '../store/topic-list.action';

export interface TopicListState {
  status: OperationStatus;
  items: TopicResponse[];
  pagination: Pagination | null;
  filter: TopicListFilter;
  error: ApplicationError | null;

  // Row-level action tracking cho updateConfig
  rowActionStatus: Record<string, OperationStatus>;
  rowActionError: Record<string, ApplicationError>;

  // Detail
  detailStatus: OperationStatus;
  detail: TopicDetailResponse | null;
  detailError: ApplicationError | null;

  // Config history
  configHistoryStatus: OperationStatus;
  configHistory: Record<string, TopicConfigHistoryEntry[]>;
  configHistoryError: ApplicationError | null;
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
