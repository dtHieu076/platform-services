import { createActionGroup, emptyProps, props } from '@ngrx/store';

import type { ApplicationError } from '../../../../core/http/http-error.util';
import type { Pagination } from '../../../../share/contracts/http';
import type { FailureListFilter, FailureListItem, FailureSummary } from '../../models';

export const FailureInboxActions = createActionGroup({
  source: 'FailureInbox',
  events: {
    'Load List': props<{ filter?: Partial<FailureListFilter> }>(),
    'Load List Success': props<{
      items: FailureListItem[];
      pagination: Pagination | null;
    }>(),
    'Load List Failure': props<{ error: ApplicationError }>(),

    'Load Summary': emptyProps(),
    'Load Summary Success': props<{ summary: FailureSummary }>(),
    'Load Summary Failure': props<{ error: ApplicationError }>(),

    'Change Filter': props<{ patch: Partial<FailureListFilter> }>(),

    'Load Roi Summary': emptyProps(),
    'Load Roi Summary Success': props<{ roi: import('../../models').RoiOverview }>(),
    'Load Roi Summary Failure': props<{ error: ApplicationError }>(),

    Refresh: emptyProps(),
    Reset: emptyProps(),
  },
});
