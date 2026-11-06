import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { CatalogListFilter, CatalogMatchResult, CatalogSuggestion, ErrorCatalogEntry } from '../../models';
import type { ErrorCatalogWritePayload } from '../../services/error-catalog.service';

export const ErrorCatalogActions = createActionGroup({
  source: 'ErrorCatalog',
  events: {
    'Load List': props<{ filter?: Partial<CatalogListFilter> }>(),
    'Load List Success': props<{ items: ErrorCatalogEntry[]; pagination: Pagination | null }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),
    'Change Filter': props<{ patch: Partial<CatalogListFilter> }>(),

    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ entry: ErrorCatalogEntry }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),

    'Open Form Create': emptyProps(),
    'Open Form Edit': props<{ entry: ErrorCatalogEntry }>(),
    'Close Form': emptyProps(),

    'Submit Form': props<{ mode: 'create' | 'edit'; id: string | null; payload: Partial<ErrorCatalogWritePayload> }>(),
    'Submit Form Success': props<{ entry: ErrorCatalogEntry; mode: 'create' | 'edit' }>(),
    'Submit Form Failure': props<{ error: ApplicationError }>(),

    'Delete Entry': props<{ id: string }>(),
    'Delete Entry Success': props<{ id: string }>(),
    'Delete Entry Failure': props<{ error: ApplicationError }>(),

    'Load Suggestions': emptyProps(),
    'Load Suggestions Success': props<{ items: CatalogSuggestion[] }>(),
    'Load Suggestions Failure': props<{ error: ApplicationError }>(),

    'Approve Suggestion': props<{ id: string }>(),
    'Approve Suggestion Success': props<{ id: string; entry: ErrorCatalogEntry }>(),
    'Approve Suggestion Failure': props<{ error: ApplicationError }>(),

    'Reject Suggestion': props<{ id: string; reason?: string }>(),
    'Reject Suggestion Success': props<{ id: string }>(),
    'Reject Suggestion Failure': props<{ error: ApplicationError }>(),

    'Run Match Test': props<{ entryId?: string; failureId: string }>(),
    'Run Match Test Success': props<{ result: CatalogMatchResult }>(),
    'Run Match Test Failure': props<{ error: ApplicationError }>(),
    'Reset Match Test': emptyProps(),

    Reset: emptyProps(),
  },
});
