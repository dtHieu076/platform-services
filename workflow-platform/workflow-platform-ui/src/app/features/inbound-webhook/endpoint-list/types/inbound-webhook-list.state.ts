import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { OperationStatus } from '../../../../share/state/operation-status';
import { WebhookEndpointResponse } from '../../models';

export interface EndpointListFilter {
  readonly page: number;
  readonly pageSize: number;
  readonly search?: string;
  readonly provider?: string;
  readonly enabled?: boolean;
  readonly sortBy: string;
  readonly sortDir: 'asc' | 'desc';
}

export interface EndpointListState {
  readonly status: OperationStatus;
  readonly items: readonly WebhookEndpointResponse[];
  readonly pagination: Pagination | null;
  readonly filter: EndpointListFilter;
  readonly error: ApplicationError | null;

  /** Row action status — key = endpoint id. */
  readonly rowActionStatus: Readonly<Record<string, OperationStatus>>;
  readonly rowActionError: Readonly<Record<string, ApplicationError>>;
}

export const initialEndpointListFilter: EndpointListFilter = {
  page: 1,
  pageSize: 20,
  sortBy: 'createdAt',
  sortDir: 'desc',
};

export const initialEndpointListState: EndpointListState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: initialEndpointListFilter,
  error: null,
  rowActionStatus: {},
  rowActionError: {},
};
