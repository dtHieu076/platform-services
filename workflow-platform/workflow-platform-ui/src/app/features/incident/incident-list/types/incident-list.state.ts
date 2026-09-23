import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { BackgroundJobResponse, IncidentListItemResponse } from '../../models/incident.models';
import { Pagination } from '../../../../share/contracts/http/pagination';
import { IncidentListFilter, IncidentStatsResponse } from '../store/incident-list.action';

export interface IncidentListState {
  status: OperationStatus;
  items: IncidentListItemResponse[];
  pagination: Pagination | null;
  filter: IncidentListFilter;
  error: ApplicationError | null;

  // Row-level action tracking (map by incident id)
  rowActionStatus: Record<string, OperationStatus>;
  rowActionError: Record<string, ApplicationError>;

  // Selection cho bulk action UI
  selectedIds: string[];

  // Bulk retry tracking
  bulkActionStatus: OperationStatus;
  bulkActionResult: any | null;
  bulkActionError: ApplicationError | null;
  bulkActionJobId: string | null;
  bulkActionJob: BackgroundJobResponse | null;

  // Stats
  statsStatus: OperationStatus;
  stats: IncidentStatsResponse | null;
  statsError: ApplicationError | null;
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
