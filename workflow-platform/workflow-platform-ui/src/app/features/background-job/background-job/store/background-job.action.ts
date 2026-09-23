import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store'; import { BackgroundJobResponse } from '../../models/index';

export const BackgroundJobActions = createActionGroup({
  source: 'BackgroundJob',
  events: {
    'Load Job': props<{ id: string }>(),
    'Load Job Success': props<{ response: BackgroundJobResponse }>(),
    'Load Job Failure': props<{ error: ApplicationError }>(),
    'Reset': emptyProps(),
  },
});
