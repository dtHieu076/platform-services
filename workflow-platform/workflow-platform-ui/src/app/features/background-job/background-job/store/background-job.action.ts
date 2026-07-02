import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { BackgroundJobResponse } from '../../../../core/api';

export const BackgroundJobActions = createActionGroup({
  source: 'BackgroundJob',
  events: {
    'Load Job': props<{ id: string }>(),
    'Load Job Success': props<{ response: BackgroundJobResponse }>(),
    'Load Job Failure': props<{ error: any }>(),
    'Reset': emptyProps(),
  },
});
