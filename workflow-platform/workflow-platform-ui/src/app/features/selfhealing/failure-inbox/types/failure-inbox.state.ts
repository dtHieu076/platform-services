import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { FailureListFilter, FailureListItem, FailureSummary } from '../../models';

export interface FailureInboxState {
  readonly status: OperationStatus;
  readonly items: readonly FailureListItem[];
  readonly pagination: Pagination | null;
  readonly filter: FailureListFilter;
  readonly error: ApplicationError | null;

  readonly summaryStatus: OperationStatus;
  readonly summary: FailureSummary | null;
  readonly summaryError: ApplicationError | null;

  readonly roiSummaryStatus: OperationStatus;
  readonly roiSummary: import('../../models').RoiOverview | null;
  readonly roiSummaryError: ApplicationError | null;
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

  summaryStatus: 'idle',
  summary: null,
  summaryError: null,

  roiSummaryStatus: 'idle',
  roiSummary: null,
  roiSummaryError: null,
};
