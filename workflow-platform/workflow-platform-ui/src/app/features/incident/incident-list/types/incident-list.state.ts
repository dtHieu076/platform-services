import {
  IncidentListItemResponse,
  Pagination,
  BackgroundJobResponse,
} from '../../../../core/api';
import { IncidentListFilter, IncidentStatsResponse } from '../store/incident-list.action';

export interface IncidentListState {
  status: 'idle' | 'loading' | 'succeeded' | 'failed';
  items: IncidentListItemResponse[];
  pagination: Pagination | null;
  filter: IncidentListFilter;
  error: any | null;

  // Row-level action tracking (map by incident id)
  rowActionStatus: Record<string, 'idle' | 'loading' | 'succeeded' | 'failed'>;
  rowActionError: Record<string, any>;

  // Selection cho bulk action UI
  selectedIds: string[];

  // Bulk retry tracking
  bulkActionStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  bulkActionResult: any | null;
  bulkActionError: any | null;
  bulkActionJobId: string | null;
  bulkActionJob: BackgroundJobResponse | null;

  // Stats
  statsStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
  stats: IncidentStatsResponse | null;
  statsError: any | null;
}

export const initialIncidentListState: IncidentListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: { page: 1, pageSize: 20, status: 'open', sortBy: 'createdAt', sortDir: 'desc' },
  error: null,
  rowActionStatus: {},
  rowActionError: {},
  selectedIds: [],
  bulkActionStatus: 'idle',
  bulkActionResult: null,
  bulkActionError: null,
  bulkActionJobId: null,
  bulkActionJob: null,
  statsStatus: 'idle',
  stats: null,
  statsError: null,
};