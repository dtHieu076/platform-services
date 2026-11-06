import type { ClassificationSource, FailureSeverity, FailureStatus, FailureType } from './failure.model';
import type { CatalogSource } from './errorCatalog.model';

export interface FailureListFilter {
  readonly processDefinitionId?: string;
  readonly elementId?: string;
  readonly status?: readonly FailureStatus[];
  readonly type?: readonly FailureType[];
  readonly severity?: readonly FailureSeverity[];
  readonly classificationSource?: ClassificationSource;
  readonly hasAiSuggestion?: boolean;
  readonly from?: string;
  readonly to?: string;
  readonly page: number;
  readonly pageSize: number;
  readonly sortBy: string;
  readonly sortDir: 'asc' | 'desc';
}

export interface CatalogListFilter {
  readonly scope?: string;
  readonly source?: CatalogSource;
  readonly search?: string;
  readonly page: number;
  readonly pageSize: number;
}
