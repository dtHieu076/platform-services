import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { OperationStatus } from '../../../../share/state/operation-status';
import type { CatalogListFilter, CatalogMatchResult, CatalogSuggestion, ErrorCatalogEntry } from '../../models';

export interface ErrorCatalogFormState {
  readonly open: boolean;
  readonly mode: 'create' | 'edit';
  readonly editingId: string | null;
  readonly status: OperationStatus;
  readonly error: ApplicationError | null;
}

export interface MatchTestState {
  readonly status: OperationStatus;
  readonly result: CatalogMatchResult | null;
  readonly error: ApplicationError | null;
}

export interface ErrorCatalogState {
  readonly status: OperationStatus;
  readonly items: readonly ErrorCatalogEntry[];
  readonly pagination: Pagination | null;
  readonly filter: CatalogListFilter;
  readonly error: ApplicationError | null;

  readonly detailStatus: OperationStatus;
  readonly detail: ErrorCatalogEntry | null;
  readonly detailError: ApplicationError | null;

  readonly suggestionsStatus: OperationStatus;
  readonly suggestions: readonly CatalogSuggestion[];
  readonly suggestionsError: ApplicationError | null;

  readonly form: ErrorCatalogFormState;
  readonly matchTest: MatchTestState;
}

export const initialCatalogFilter: CatalogListFilter = {
  page: 1,
  pageSize: 20,
};

export const initialErrorCatalogState: ErrorCatalogState = {
  status: 'idle',
  items: [],
  pagination: null,
  filter: initialCatalogFilter,
  error: null,

  detailStatus: 'idle',
  detail: null,
  detailError: null,

  suggestionsStatus: 'idle',
  suggestions: [],
  suggestionsError: null,

  form: { open: false, mode: 'create', editingId: null, status: 'idle', error: null },
  matchTest: { status: 'idle', result: null, error: null },
};
