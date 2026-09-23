import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DashboardOverviewResponse } from '../../models';

export const DashboardActions = createActionGroup({
  source: 'Dashboard',
  events: {
    'Load Overview': emptyProps(),
    'Load Overview Success': props<{ response: DashboardOverviewResponse }>(),
    'Load Overview Failure': props<{ error: ApplicationError }>(),
  },
});
