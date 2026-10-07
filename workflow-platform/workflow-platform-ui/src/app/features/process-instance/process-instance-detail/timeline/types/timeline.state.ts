import { ApplicationError } from '../../../../../core/http/http-error.util';
import { OperationStatus } from '../../../../../share/state/operation-status';
import { TimelineEvent } from '../../../models';
import { TimelineFilterCategory } from './timeline.interface';

export interface TimelineState {
  readonly status: OperationStatus;
  readonly error: ApplicationError | null;
  readonly instanceId: string | null;

  readonly events: TimelineEvent[];
  readonly totalItems: number;
  readonly page: number;
  readonly pageSize: number;
  readonly loadingMore: boolean;

  readonly expandedEventIds: ReadonlySet<string>;
  readonly filterCategory: TimelineFilterCategory;
  readonly onlyErrors: boolean;
  readonly searchQuery: string;
}

export const initialTimelineState: TimelineState = {
  status: 'idle',
  error: null,
  instanceId: null,
  events: [],
  totalItems: 0,
  page: 1,
  pageSize: 50,
  loadingMore: false,
  expandedEventIds: new Set(),
  filterCategory: 'ALL',
  onlyErrors: false,
  searchQuery: '',
};
