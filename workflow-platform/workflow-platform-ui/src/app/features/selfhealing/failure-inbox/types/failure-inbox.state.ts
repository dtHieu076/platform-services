import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { FailureListFilter, FailureListItem } from '../../models';

export interface FailureInboxState {
  readonly status: OperationStatus;
  readonly items: readonly FailureListItem[];
  readonly pagination: Pagination | null;
  readonly filter: FailureListFilter;
  readonly error: ApplicationError | null;
}

export const initialFailureListFilter: FailureListFilter = {
  page: 1,
  pageSize: 20,
  sortBy: 'detectedAt',
  sortDir: 'desc',
};

export const initialFailureInboxState: FailureInboxState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: initialFailureListFilter,
  error: null,
};
