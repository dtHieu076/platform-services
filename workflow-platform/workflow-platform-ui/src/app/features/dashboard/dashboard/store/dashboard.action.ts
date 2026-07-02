import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { DashboardOverviewResponse } from '../../../../core/api';

export const DashboardActions = createActionGroup({
  source: 'Dashboard',
  events: {
    'Load Overview': emptyProps(),
    'Load Overview Success': props<{ response: DashboardOverviewResponse }>(),
    'Load Overview Failure': props<{ error: any }>(),
  },
});
